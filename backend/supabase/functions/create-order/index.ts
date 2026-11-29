// PSSGMM Authoritative Server-Side Order Creation Edge Function
// Computes totals strictly from PostgreSQL product prices & verifies variant stock.
// Never trusts client-supplied unit prices or totals.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";
import { verifyAppCheckHeader } from "../_shared/app_check.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405 });
  const appCheck = verifyAppCheckHeader(req);
  if (!appCheck.ok) {
    return Response.json({ error: appCheck.result.reason }, { status: appCheck.status ?? 401 });
  }
  const authHeader = req.headers.get("Authorization");
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");

  if (!supabaseUrl || !anonKey || !serviceRoleKey) {
    return Response.json({ error: "Supabase secrets not configured" }, { status: 503 });
  }

  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader ?? "" } }
  });
  const { data: { user }, error: authErr } = await userClient.auth.getUser();
  if (authErr || !user) return Response.json({ error: "Unauthorized" }, { status: 401 });

  const body = await req.json();
  const items = Array.isArray(body.items) ? body.items : [];
  const shippingAddress = String(body.shipping_address ?? "").trim();
  const idempotencyKey = String(body.idempotency_key ?? "").trim();

  if (items.length === 0 || shippingAddress.length < 5 || !idempotencyKey) {
    return Response.json({ error: "Items, shipping_address, and idempotency_key are required" }, { status: 400 });
  }

  const adminClient = createClient(supabaseUrl, serviceRoleKey);
  let computedTotal = 0;
  const resolvedLines: Array<{ variantId: string; quantity: number; unitPrice: number }> = [];

  for (const item of items) {
    const qty = Number(item.quantity ?? 0);
    if (!Number.isInteger(qty) || qty <= 0 || qty > 50) {
      return Response.json({ error: "Invalid item quantity" }, { status: 400 });
    }
    const { data: variant } = await adminClient
      .from("product_variants")
      .select("id, stock_qty, products(price_myr, is_active)")
      .eq("product_id", String(item.product_id))
      .eq("size_label", String(item.size))
      .maybeSingle();

    const prod = Array.isArray(variant?.products) ? variant?.products[0] : variant?.products;
    if (!variant || !prod?.is_active || variant.stock_qty < qty) {
      return Response.json({ error: `Insufficient stock for product ${item.product_id}` }, { status: 409 });
    }

    const price = Number(prod.price_myr);
    computedTotal += price * qty;
    resolvedLines.push({ variantId: variant.id, quantity: qty, unitPrice: price });
  }

  const orderNumber = `ORD-${new Date().getFullYear()}-${crypto.randomUUID().slice(0, 8).toUpperCase()}`;
  const { data: orderRow, error: orderErr } = await adminClient
    .from("orders")
    .insert({
      order_number: orderNumber,
      user_id: user.id,
      total_myr: computedTotal.toFixed(2),
      status: "awaiting_payment",
      shipping_address: shippingAddress,
      idempotency_key: idempotencyKey
    })
    .select()
    .single();

  if (orderErr || !orderRow) {
    return Response.json({ error: orderErr?.message ?? "Order creation failed" }, { status: 409 });
  }

  for (const line of resolvedLines) {
    await adminClient.from("order_items").insert({
      order_id: orderRow.id,
      variant_id: line.variantId,
      quantity: line.quantity,
      unit_price_myr: line.unitPrice.toFixed(2)
    });
  }

  return Response.json({
    order_id: orderRow.id,
    order_number: orderRow.order_number,
    total_myr: orderRow.total_myr,
    status: orderRow.status
  });
});
