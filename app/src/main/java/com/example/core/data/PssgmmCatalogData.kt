package com.example.core.data

import com.example.core.common.Announcement
import com.example.core.common.AppNotification
import com.example.core.common.AudiobookItem
import com.example.core.common.AudiobookTrack
import com.example.core.common.BookChapter
import com.example.core.common.BookItem
import com.example.core.common.ChatMessage
import com.example.core.common.CommunityGroup
import com.example.core.common.CommunityPost
import com.example.core.common.ConversationSummary
import com.example.core.common.DirectoryMember
import com.example.core.common.EventItem
import com.example.core.common.FreeTierQuotaMetric
import com.example.core.common.MembershipStatus
import com.example.core.common.MessageSyncStatus
import com.example.core.common.ProductItem
import com.example.core.common.VisibilityScope

/**
 * Local offline reference & clearly labeled demonstration dataset for initial UI rendering
 * when Environment A Supabase credentials have not yet been configured in Secrets.
 * Live transactional actions always route through SupabaseClient and never simulate approvals.
 */
object PssgmmCatalogData {

    val malaysiaStates = listOf(
        "Selangor", "Wilayah Persekutuan Kuala Lumpur", "Johor", "Kedah",
        "Kelantan", "Melaka", "Negeri Sembilan", "Pahang",
        "Perak", "Perlis", "Pulau Pinang", "Sabah", "Sarawak", "Terengganu"
    )

    val membershipCategories = listOf(
        "Ahli Biasa (Dewasa)",
        "Ahli Remaja / Pelajar",
        "Ahli Seumur Hidup",
        "Jurulatih Bertauliah",
        "Ahli Kehormat"
    )

    val sampleAnnouncements = listOf(
        Announcement(
            id = "ann-001",
            title = "Takwim Latihan Pusat & Istiadat Pemakaian Bengkung 2026",
            summary = "Panduan penyertaan gelanggang negeri bagi sesi penilaian peringkat asas dan lanjutan.",
            body = "Semua pengerusi gelanggang negeri dan jurulatih bertauliah dimohon mengemaskini senarai calon ujian bengkung melalui portal pentadbiran masing-masing sebelum tarikh tutup rasmi. Pematuhan protokol pakaian rasmi PSSGMM dan kad keahlian digital adalah diwajibkan sepanjang istiadat berlangsung.",
            category = "Pekeliling Rasmi",
            publishedAt = "25 Nov 2026",
            isPinned = true,
            scope = VisibilityScope.ADMIN_ANNOUNCEMENT
        ),
        Announcement(
            id = "ann-002",
            title = "Pematuhan Piawaian Pengurusan Rekod & Privasi Ahli",
            summary = "Pengaktifan pengesahan QR keahlian tanpa pendedahan nombor kad pengenalan.",
            body = "Selaras dengan prinsip perlindungan data peribadi (PDPA) dan keselamatan digital persatuan, kad keahlian digital kini menggunakan rujukan kriptografi terhad untuk tujuan pengesahan kehadiran majlis dan latihan.",
            category = "Keselamatan & Tadbir Urus",
            publishedAt = "18 Nov 2026",
            isPinned = false,
            scope = VisibilityScope.PUBLIC
        )
    )

    val sampleCommunityPosts = listOf(
        CommunityPost(
            id = "post-001",
            authorId = "usr-majlis",
            authorName = "Sekretariat Agung PSSGMM",
            authorRole = "Pentadbir Rasmi",
            branchName = "Ibu Pejabat Kebangsaan",
            title = "Penghayatan Tiga Teras Lambang: Berani, Amanah, Ikhlas",
            content = "Setinggi-tinggi penghargaan kepada barisan jurulatih negeri yang konsisten membimbing anak-anak gayong dalam adab gelanggang dan disiplin rohani. Perkongsian laporan bergambar aktiviti gelanggang boleh dimuat naik melalui saluran rasmi cawangan.",
            createdAt = "2 jam lalu",
            scope = VisibilityScope.ADMIN_ANNOUNCEMENT,
            isPinned = true,
            reactionCount = 48,
            commentCount = 12
        ),
        CommunityPost(
            id = "post-002",
            authorId = "usr-selangor",
            authorName = "Cikgu Ahmad Firdaus",
            authorRole = "Jurulatih Kanan",
            branchName = "Gelanggang Utama Bangi",
            title = "Nota Ringkas Sesi Pemantapan Elakan & Kuncian Asas",
            content = "Sesi latihan minggu hadapan akan memberi tumpuan kepada keseimbangan tapak empat serta transisi langkah yang kemas tanpa membebankan sendi lutut. Sila bawa pakaian silat rasmi dan air minuman secukupnya.",
            createdAt = "Semalam",
            scope = VisibilityScope.APPROVED_ONLY,
            isPinned = false,
            reactionCount = 29,
            commentCount = 7
        )
    )

    val sampleGroups = listOf(
        CommunityGroup(
            id = "grp-kebangsaan",
            name = "Forum Majlis Jurulatih & Cawangan",
            branchOrScope = "Kebangsaan • Ahli Sah",
            memberCount = 312,
            description = "Penyelarasan kurikulum latihan, pemantapan adab gelanggang dan perkongsian takwim peringkat negeri.",
            isJoined = true
        ),
        CommunityGroup(
            id = "grp-bangi",
            name = "Gelanggang Utama Bangi, Selangor",
            branchOrScope = "Cawangan Negeri Selangor",
            memberCount = 94,
            description = "Hebahan jadual latihan mingguan, kehadiran sesi malam dan aktiviti kemasyarakatan.",
            isJoined = true
        ),
        CommunityGroup(
            id = "grp-johor",
            name = "Gabungan Gelanggang Selatan (Johor)",
            branchOrScope = "Cawangan Negeri Johor",
            memberCount = 148,
            description = "Komuniti ahli dan penggerak persatuan di daerah Johor Bahru, Batu Pahat dan Muar.",
            isJoined = false
        )
    )

    val sampleDirectory = listOf(
        DirectoryMember("dir-1", "Haji Wan Mohd Zaki", "Penasihat Adat & Istiadat", "Ibu Pejabat Kebangsaan", "Kuala Lumpur", MembershipStatus.APPROVED),
        DirectoryMember("dir-2", "Cikgu Ahmad Firdaus", "Jurulatih Kanan", "Gelanggang Utama Bangi", "Selangor", MembershipStatus.APPROVED),
        DirectoryMember("dir-3", "Ustaz Mohd Ridzuan", "Pembimbing Kerohanian", "Gelanggang Alor Setar", "Kedah", MembershipStatus.APPROVED),
        DirectoryMember("dir-4", "Puan Norazlina Salleh", "Setiausaha Cawangan", "Gelanggang Larkin", "Johor", MembershipStatus.APPROVED)
    )

    val sampleBooks = listOf(
        BookItem(
            id = "kitab-adab-01",
            title = "Risalah Adab & Prinsip Gayong Ma'arifat",
            subtitle = "Himpunan asas tatatertib penuntut, amanah perguruan dan ikrar kesetiaan.",
            author = "Unit Penerbitan & Sejarah PSSGMM",
            category = "Teras Perguruan",
            languageTags = listOf("Bahasa Melayu", "Arab / Jawi"),
            totalChapters = 3,
            lastReadChapterIndex = 0,
            isOfflineAvailable = true
        ),
        BookItem(
            id = "kitab-sejarah-02",
            title = "Sejarah Warisan & Susur Galur Seni Silat Melayu",
            subtitle = "Dokumentasi etika kepahlawanan, busana tradisional dan simbolisme lambang.",
            author = "Arkib Warisan PSSGMM",
            category = "Sejarah & Warisan",
            languageTags = listOf("Bahasa Melayu", "Jawi"),
            totalChapters = 2,
            lastReadChapterIndex = 0,
            isOfflineAvailable = true
        )
    )

    val sampleChapters = listOf(
        BookChapter(
            id = "ch-1-1",
            bookId = "kitab-adab-01",
            chapterNumber = 1,
            title = "Fasal Pertama: Ikhlas, Amanah dan Berani",
            arabicOrJawiHeading = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            arabicOrJawiExcerpt = "براني • امانه • اخلاص\nمَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
            malayText = "Tiga kalimah teras yang tertera pada panji rasmi persatuan — Berani, Amanah dan Ikhlas — merupakan tunjang pembinaan sahsiah setiap ahli.\n\n1. Keberanian hakiki berpaksikan kebenaran dan kawalan diri, bukan sifat angkuh atau melulu.\n2. Amanah menuntut setiap ahli memelihara maruah diri, rahsia perguruan serta tanggungjawab terhadap keluarga, masyarakat dan tanah air.\n3. Keikhlasan menyucikan niat menuntut ilmu persilatan semata-mata mencari keredhaan Ilahi dan manfaat sesama insan.",
            sourceCitation = "Sumber rujukan: Dokumen Teras PSSGMM (Teks Dipelihara Mengikut Ejaan Asal)"
        ),
        BookChapter(
            id = "ch-1-2",
            bookId = "kitab-adab-01",
            chapterNumber = 2,
            title = "Fasal Kedua: Adab Memasuki Gelanggang",
            arabicOrJawiHeading = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ",
            arabicOrJawiExcerpt = "اَلْأَدَبُ فَوْقَ الْعِلْمِ",
            malayText = "Setiap penuntut wajib mendahulukan salam, menjaga kesopanan pakaian serta mematuhi arahan jurulatih bertugas sebelum memulakan sebarang gerak latihan.\n\nGelanggang ialah tempat menyemai persaudaraan dan disiplin. Pertelingkahan peribadi hendaklah ditinggalkan di luar batas gelanggang, dan setiap teguran daripada guru atau jurulatih diterima dengan hati yang terbuka.",
            sourceCitation = "Sumber rujukan: Garis Panduan Tatatertib Gelanggang PSSGMM"
        ),
        BookChapter(
            id = "ch-1-3",
            bookId = "kitab-adab-01",
            chapterNumber = 3,
            title = "Fasal Ketiga: Tanggungjawab Sosial & Persaudaraan",
            arabicOrJawiHeading = "وَتَعَاوَنُوا عَلَى الْبِرِّ وَالتَّقْوَىٰ",
            arabicOrJawiExcerpt = "إِنَّمَا الْمُؤْمِنُونَ إِخْوَةٌ",
            malayText = "Ilmu bela diri yang dipelajari tidak sesekali digunakan untuk menindas golongan yang lemah. Ahli diseru menjadi contoh teladan dalam komuniti melalui sifat saling menghormati, membantu jiran tetangga serta memelihara keharmonian negara.",
            sourceCitation = "Sumber rujukan: Piagam Persaudaraan Ahli PSSGMM"
        ),
        BookChapter(
            id = "ch-2-1",
            bookId = "kitab-sejarah-02",
            chapterNumber = 1,
            title = "Bab 1: Simbolisme Keris, Sundang dan Rangkai Padi",
            arabicOrJawiHeading = "براني • امانه • اخلاص",
            arabicOrJawiExcerpt = null,
            malayText = "Lambang persatuan menggabungkan unsur kepahlawanan Nusantara dengan kesantunan budi bahasa. Rangkai padi yang melingkari perisai membawa maksud semakin tinggi ilmu di dada, semakin merendah diri sikap pengamalnya sebagaimana resmi padi yang makin berisi makin tunduk.",
            sourceCitation = "Sumber rujukan: Huraian Rasmi Lambang PSSGMM"
        ),
        BookChapter(
            id = "ch-2-2",
            bookId = "kitab-sejarah-02",
            chapterNumber = 2,
            title = "Bab 2: Pemakaian Busana & Tengkolok",
            arabicOrJawiHeading = null,
            arabicOrJawiExcerpt = null,
            malayText = "Busana silat bukan sekadar pakaian seragam, malah lambang jati diri Melayu yang kemas, menutup aurat dan memudahkan pergerakan tangkas ketika latihan atau majlis istiadat.",
            sourceCitation = "Sumber rujukan: Panduan Istiadat & Busana PSSGMM"
        )
    )

    val sampleAudiobooks = listOf(
        AudiobookItem(
            id = "aud-01",
            title = "Syarahan Adab Penuntut Ilmu & Gelanggang",
            narrator = "Ustaz Mohd Ridzuan",
            category = "Kuliah & Bimbingan",
            totalDurationLabel = "34 minit • 2 Bahagian",
            trackCount = 2,
            isDownloadedOffline = false
        ),
        AudiobookItem(
            id = "aud-02",
            title = "Sejarah Kepahlawanan & Nilai Amanah",
            narrator = "Haji Wan Mohd Zaki",
            category = "Warisan",
            totalDurationLabel = "22 minit • 2 Bahagian",
            trackCount = 2,
            isDownloadedOffline = false
        )
    )

    val sampleTracks = listOf(
        AudiobookTrack(
            id = "trk-01",
            audiobookId = "aud-01",
            trackNumber = 1,
            title = "Bahagian 1: Niat & Keikhlasan dalam Persilatan",
            durationSeconds = 960,
            streamUrl = "" // Populated dynamically via short-lived Supabase Storage signed URL
        ),
        AudiobookTrack(
            id = "trk-02",
            audiobookId = "aud-01",
            trackNumber = 2,
            title = "Bahagian 2: Menghormati Guru & Sahabat Segelanggang",
            durationSeconds = 1080,
            streamUrl = ""
        ),
        AudiobookTrack(
            id = "trk-03",
            audiobookId = "aud-02",
            trackNumber = 1,
            title = "Bahagian 1: Asas Jati Diri Gayong Ma'arifat",
            durationSeconds = 660,
            streamUrl = ""
        ),
        AudiobookTrack(
            id = "trk-04",
            audiobookId = "aud-02",
            trackNumber = 2,
            title = "Bahagian 2: Peranan Gelanggang dalam Masyarakat",
            durationSeconds = 660,
            streamUrl = ""
        )
    )

    val sampleEvents = listOf(
        EventItem(
            id = "evt-01",
            title = "Seminar Pemantapan Kurikulum & Adab Jurulatih 2026",
            category = "Seminar",
            dateLabel = "12 Disember 2026",
            timeLabel = "8:30 Pagi – 4:30 Petang",
            venue = "Dewan Serbaguna Kompleks Belia, Bangi",
            branchName = "Ibu Pejabat Kebangsaan",
            capacity = 180,
            registeredCount = 142,
            isRegistered = false,
            attendanceQrRef = "pssgmm://event?id=evt-01"
        ),
        EventItem(
            id = "evt-02",
            title = "Latihan Pusat Peringkat Negeri Selangor",
            category = "Latihan Pusat",
            dateLabel = "19 Disember 2026",
            timeLabel = "8:00 Malam – 10:45 Malam",
            venue = "Gelanggang Utama Seksyen 9, Bandar Baru Bangi",
            branchName = "Cawangan Selangor",
            capacity = 80,
            registeredCount = 67,
            isRegistered = false,
            attendanceQrRef = "pssgmm://event?id=evt-02"
        ),
        EventItem(
            id = "evt-03",
            title = "Majlis Istiadat Penganugerahan Bengkung & Sandang",
            category = "Istiadat",
            dateLabel = "27 Disember 2026",
            timeLabel = "9:00 Pagi – 1:00 Tengah Hari",
            venue = "Pusat Konvensyen Kebangsaan, Putrajaya",
            branchName = "Ibu Pejabat Kebangsaan",
            capacity = 250,
            registeredCount = 250,
            isRegistered = false,
            isWaitlisted = false,
            attendanceQrRef = "pssgmm://event?id=evt-03"
        )
    )

    val sampleProducts = listOf(
        ProductItem(
            id = "prd-busana-01",
            name = "Baju Melayu Silat Rasmi PSSGMM (Hitam Pekat)",
            category = "Busana Silat",
            priceMyr = 135.00,
            stockCount = 24,
            sizes = listOf("S", "M", "L", "XL", "2XL"),
            description = "Kain kapas tahan lasak dengan jahitan dua lapis khas untuk pergerakan latihan dan istiadat rasmi."
        ),
        ProductItem(
            id = "prd-tanjak-02",
            name = "Tanjak Warisan Lipatan Rasmi Bersulam Lambang",
            category = "Tanjak & Bengkung",
            priceMyr = 85.00,
            stockCount = 14,
            sizes = listOf("Saiz Laras Standard"),
            description = "Dijahit kemas menggunakan fabrik songket tenun tempatan bersama pin lambang rasmi."
        ),
        ProductItem(
            id = "prd-kitab-03",
            name = "Buku Koleksi Adab & Sejarah PSSGMM (Edisi Cetak)",
            category = "Penerbitan",
            priceMyr = 45.00,
            stockCount = 40,
            sizes = listOf("Kulit Keras"),
            description = "Cetakan rasmi kertas gading berkualiti tinggi beserta teks Jawi dan rujukan sahih."
        )
    )

    val sampleConversations = listOf(
        ConversationSummary(
            id = "conv-sekretariat",
            title = "Sekretariat Keahlian Kebangsaan",
            isGroup = false,
            lastMessagePreview = "Sebarang semakan dokumen permohonan diproses dalam 3–5 hari bekerja.",
            lastTimestamp = "10:15 PG",
            unreadCount = 1,
            isPinned = true,
            isOnline = true,
            peerUserId = "peer-sekretariat"
        ),
        ConversationSummary(
            id = "conv-bangi",
            title = "Kumpulan Gelanggang Bangi",
            isGroup = true,
            lastMessagePreview = "Cikgu Firdaus: Peringatan bawa kad keahlian digital Jumaat ini.",
            lastTimestamp = "Semalam",
            unreadCount = 0,
            isPinned = false,
            isOnline = false,
            peerUserId = "peer-group-bangi"
        )
    )

    val sampleInitialMessages = mapOf(
        "conv-sekretariat" to listOf(
            ChatMessage(
                id = "msg-1",
                clientMessageId = "seed-1",
                conversationId = "conv-sekretariat",
                senderId = "peer-sekretariat",
                senderName = "Sekretariat PSSGMM",
                body = "Assalamualaikum. Saluran ini digunakan untuk pertanyaan rasmi berkenaan keahlian dan pengesahan cawangan.",
                timestampLabel = "10:14 PG",
                isFromMe = false,
                syncStatus = MessageSyncStatus.DELIVERED
            )
        ),
        "conv-bangi" to listOf(
            ChatMessage(
                id = "msg-2",
                clientMessageId = "seed-2",
                conversationId = "conv-bangi",
                senderId = "usr-selangor",
                senderName = "Cikgu Ahmad Firdaus",
                body = "Assalamualaikum semua. Latihan malam Jumaat bermula jam 8:30 malam tepat.",
                timestampLabel = "Semalam",
                isFromMe = false,
                syncStatus = MessageSyncStatus.READ
            )
        )
    )

    val sampleNotifications = listOf(
        AppNotification(
            id = "not-1",
            category = "Pengumuman",
            title = "Takwim Istiadat 2026 Diterbitkan",
            summary = "Sila semak jadual latihan pusat dan pemakaian bengkung negeri masing-masing.",
            createdAt = "Hari ini, 9:00 PG",
            isRead = false
        ),
        AppNotification(
            id = "not-2",
            category = "Keselamatan",
            title = "Storan Sesi Android Keystore Aktif",
            summary = "Sesi ahli dilindungi penyulitan AES-256-GCM pada peranti ini.",
            createdAt = "Semalam",
            isRead = true
        )
    )

    val freeTierQuotas = listOf(
        FreeTierQuotaMetric("Supabase Free", "Pangkalan Data PostgreSQL", "~18 MB (Anggaran)", "500 MB", 0.04f, true),
        FreeTierQuotaMetric("Supabase Free", "Storan Fail & Audio", "~45 MB (Anggaran)", "1 GB", 0.05f, true),
        FreeTierQuotaMetric("Supabase Free", "Mesej Realtime Bulanan", "Pemantauan Aktif", "2 Juta Mesej", 0.02f, true),
        FreeTierQuotaMetric("Firebase Spark", "FCM Notifikasi Tolak", "Percuma Tanpa Had", "Pelan Spark (RM0)", 0.01f, true),
        FreeTierQuotaMetric("Cloudflare Free", "DNS, TLS & WAF Asas", "Sedia Diproksi", "100k Req/Hari Workers", 0.01f, true)
    )
}
