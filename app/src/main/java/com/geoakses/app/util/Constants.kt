package com.geoakses.app.util

import com.geoakses.app.BuildConfig
import com.geoakses.app.data.model.Route
import com.geoakses.app.data.model.Stop

object Constants {
    val BASE_URL: String = BuildConfig.API_BASE_URL
    const val NETWORK_TIMEOUT = 10L
    const val DATASTORE_NAME = "geoakses_preferences"
    const val BANDUNG_LATITUDE = -6.917464
    const val BANDUNG_LONGITUDE = 107.619123
    const val DEFAULT_MAP_ZOOM = 13.5

    val SOURCED_ROUTES: List<Route> = buildList {
        // 1. BUS KOTA & BANDUNG RAYA (TMB & METRO JABAR TRANS)
        add(bus("TMB-K1", "TMB K1", "Cibiru – Cibeureum", "Bundaran Cibiru", "Batas Kota Cibeureum", "TMB", 4000, "05:30–16:30 / 05:30–17:30", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Koridor 1 Trans Metro Bandung (via Jl. Soekarno-Hatta). Tarif umum Rp4.000, pelajar Rp2.000."))
        add(bus("TMB-K2", "TMB K2", "Cicaheum – Cibeureum", "Terminal Cicaheum", "Batas Kota Cibeureum", "TMB", 4000, "05:30–17:00 / 05:30–17:30", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Koridor 2 Trans Metro Bandung (via Jl. Ahmad Yani – Asia Afrika – Sudirman). Tarif umum Rp4.000, pelajar Rp2.000."))
        add(bus("TMB-K3", "TMB K3", "Cicaheum – Sarijadi", "Terminal Cicaheum", "Sarijadi", "TMB", 4000, "05:00–16:00", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Koridor 3 Trans Metro Bandung (via Jl. Surapati – Pasteur – Surya Sumantri). Tarif umum Rp4.000."))
        add(bus("TMB-K4", "TMB K4", "Simpang Antapani – Leuwipanjang", "Simpang Antapani", "Terminal Leuwipanjang", "TMB", 4000, "05:30–15:00 / 06:00–16:30", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Koridor 4 Trans Metro Bandung (via Jl. Jakarta – Laswi – BKR – Leuwi Panjang). Tarif umum Rp4.000."))
        add(bus("TMB-K5", "TMB K5", "Terminal Antapani – Stasiun Hall", "Terminal Antapani", "Stasiun Hall", "TMB", 4000, "05:30–16:00 / 06:30–15:00", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Koridor 5 Trans Metro Bandung (via Jl. Jakarta – Braga – Suniaraja). Tarif umum Rp4.000."))
        add(bus("TMB-F1", "TMB F1", "Stasiun Hall – Gunung Batu", "Stasiun Hall", "Gunung Batu", "TMB", 4000, "06:00–15:00 / 06:00–15:30", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Feeder 1 Trans Metro Bandung. Tarif umum Rp4.000."))
        add(bus("TMB-F2", "TMB F2", "Summarecon Mall – Cibeureum", "Summarecon Mall Bandung", "Cibeureum", "TMB", 4000, "06:30–15:00", "#22C55E", "official", "https://uptangkutan-bandung.id/news/trans-metro-bandung", "Feeder 2 Trans Metro Bandung (via Gedebage – Soekarno-Hatta). Tarif umum Rp4.000."))

        add(bus("MJT-1", "MJT 1", "Leuwipanjang – Soreang", "Terminal Leuwipanjang", "Soreang", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 1 Metro Jabar Trans (via Tol Soroja). Tarif standar Rp4.900, tarif khusus Rp2.000."))
        add(bus("MJT-2", "MJT 2", "Alun-Alun Bandung – Kota Baru Parahyangan", "Alun-Alun Bandung", "Kota Baru Parahyangan", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 2 Metro Jabar Trans (via Cimahi – Padalarang). Tarif standar Rp4.900."))
        add(bus("MJT-3", "MJT 3", "Baleendah – BEC", "Baleendah", "Bandung Electronic Center (BEC)", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 3 Metro Jabar Trans (via Dayeuhkolot – Buahbatu – Merdeka). Tarif standar Rp4.900."))
        add(bus("MJT-4", "MJT 4", "Leuwipanjang – Dago", "Terminal Leuwipanjang", "Terminal Dago", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 4 Metro Jabar Trans (via Merdeka – Ir. H. Juanda). Tarif standar Rp4.900."))
        add(bus("MJT-5", "MJT 5", "Dipatiukur – Jatinangor", "Dipatiukur", "Jatinangor", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 5 Metro Jabar Trans (via Tol Moh. Toha – Cileunyi). Tarif standar Rp4.900."))
        add(bus("MJT-6", "MJT 6", "Leuwipanjang – Majalaya", "Terminal Leuwipanjang", "Majalaya", "MJT", 4900, "05:00–20:00 (cek operator)", "#3B82F6", "mixed", "Dishub Jawa Barat & Transport for Bandung", "Koridor 6 Metro Jabar Trans (via Buahbatu – Ciparay). Tarif standar Rp4.900."))
        add(bus("MJT-FD1", "MJT FD1", "Simpang Soetta Kiaracondong – Pasar Baru ABC", "Simpang Soetta Kiaracondong", "Pasar Baru ABC", "MJT", 0, "Belum tersedia", "#3B82F6", "community", "Transport for Bandung", "Feeder 1 Metro Jabar Trans. Tarif dan jadwal rinci belum diverifikasi operator."))
        add(bus("MJT-FD2", "MJT FD2", "Cicadas – Elang", "Cicadas", "Elang", "MJT", 0, "Belum tersedia", "#3B82F6", "community", "Transport for Bandung", "Feeder 2 Metro Jabar Trans. Tarif dan jadwal rinci belum diverifikasi operator."))

        // 2. ANGKOT KOTA BANDUNG (35 TRAYEK RESMI DISHUB KOTA BANDUNG)
        add(angkot("ANG-01A", "Angkot 01A", "Abdul Muis – Cicaheum (via Binong)", "Terminal Abdul Muis (Kebon Kalapa)", "Terminal Cicaheum", "Trayek resmi Dishub Kota Bandung via Pungkur – Karapitan – Gatot Subroto – Binong – Kiaracondong."))
        add(angkot("ANG-01B", "Angkot 01B", "Abdul Muis – Cicaheum (via Aceh)", "Terminal Abdul Muis (Kebon Kalapa)", "Terminal Cicaheum", "Trayek resmi Dishub Kota Bandung via Dewi Sartika – Merdeka – Aceh – Taman Pramuka – Ahmad Yani."))
        add(angkot("ANG-02", "Angkot 02", "Abdul Muis – Dago", "Terminal Abdul Muis (Kebon Kalapa)", "Terminal Dago", "Trayek resmi Dishub Kota Bandung via Merdeka – Riau – Ir. H. Juanda (Dago)."))
        add(angkot("ANG-03", "Angkot 03", "Abdul Muis – Ledeng", "Terminal Abdul Muis (Kebon Kalapa)", "Terminal Ledeng", "Trayek resmi Dishub Kota Bandung via Pasirkaliki – Sukajadi – Dr. Setiabudi."))
        add(angkot("ANG-04", "Angkot 04", "Abdul Muis – Elang", "Terminal Abdul Muis (Kebon Kalapa)", "Sub-Terminal Elang", "Trayek resmi Dishub Kota Bandung via Pungkur – Astana Anyar – Jamika – Rajawali."))
        add(angkot("ANG-05", "Angkot 05", "Cicaheum – Ledeng", "Terminal Cicaheum", "Terminal Ledeng", "Trayek resmi Dishub Kota Bandung via Pahlawan – Surapati – Cihampelas – Setiabudi."))
        add(angkot("ANG-06", "Angkot 06", "Cicaheum – Ciroyom", "Terminal Cicaheum", "Terminal Ciroyom", "Trayek resmi Dishub Kota Bandung via Suci – Gasibu – Pasirkaliki – Pajajaran."))
        add(angkot("ANG-07", "Angkot 07", "Cicaheum – Ciwastra – Derwati", "Terminal Cicaheum", "Derwati (Ciwastra)", "Trayek resmi Dishub Kota Bandung via Kiaracondong – Buahbatu – Ciwastra."))
        add(angkot("ANG-08", "Angkot 08", "Cicaheum – Cibaduyut", "Terminal Cicaheum", "Terminal Cibaduyut", "Trayek resmi Dishub Kota Bandung via Kiaracondong – Soekarno-Hatta – Leuwi Panjang."))
        add(angkot("ANG-09", "Angkot 09", "Stasiun Hall – Dago", "Terminal Stasiun Hall", "Terminal Dago", "Trayek resmi Dishub Kota Bandung via Kebon Jati – Merdeka – Ir. H. Juanda (Dago)."))
        add(angkot("ANG-10", "Angkot 10", "Stasiun Hall – Sadang Serang", "Terminal Stasiun Hall", "Terminal Sadang Serang", "Trayek resmi Dishub Kota Bandung via Braga – Riau – Diponegoro – Pahlawan."))
        add(angkot("ANG-11A", "Angkot 11A", "Stasiun Hall – Ciumbuleuit (via Eyckman)", "Terminal Stasiun Hall", "Ciumbuleuit", "Trayek resmi Dishub Kota Bandung via Pasirkaliki – Prof. Eyckman – Ciumbuleuit."))
        add(angkot("ANG-11B", "Angkot 11B", "Stasiun Hall – Ciumbuleuit (via Cihampelas)", "Terminal Stasiun Hall", "Ciumbuleuit", "Trayek resmi Dishub Kota Bandung via Wastukencana – Cihampelas – Ciumbuleuit."))
        add(angkot("ANG-12", "Angkot 12", "Stasiun Hall – Gedebage", "Terminal Stasiun Hall", "Terminal Gedebage", "Trayek resmi Dishub Kota Bandung via Asia Afrika – Gatot Subroto – Soekarno-Hatta."))
        add(angkot("ANG-13", "Angkot 13", "Stasiun Hall – Sarijadi", "Terminal Stasiun Hall", "Sarijadi", "Trayek resmi Dishub Kota Bandung via Pasirkaliki – Sukajadi – Surya Sumantri – Sarijadi."))
        add(angkot("ANG-14", "Angkot 14", "Stasiun Hall – Gunung Batu", "Terminal Stasiun Hall", "Gunung Batu", "Trayek resmi Dishub Kota Bandung via Pajajaran – Dr. Djunjunan (Pasteur) – Gunung Batu."))
        add(angkot("ANG-15", "Angkot 15", "Margahayu Raya – Ledeng", "Margahayu Raya", "Terminal Ledeng", "Trayek resmi Dishub Kota Bandung via Buahbatu – Martanegara – Suci – Setiabudi."))
        add(angkot("ANG-16", "Angkot 16", "Riung Bandung – Dago", "Riung Bandung", "Terminal Dago", "Trayek resmi Dishub Kota Bandung via Soekarno-Hatta – Kiaracondong – Supratman – Dago."))
        add(angkot("ANG-17", "Angkot 17", "Caringin – Dago", "Pasar Induk Caringin", "Terminal Dago", "Trayek resmi Dishub Kota Bandung via Kopo – Pasirkoja – Astana Anyar – Merdeka – Dago."))
        add(angkot("ANG-18", "Angkot 18", "Panghegar Permai – Dipatiukur", "Panghegar Permai", "Dipatiukur", "Trayek resmi Dishub Kota Bandung via Ujungberung – Cicaheum – Surapati – Dipatiukur."))
        add(angkot("ANG-19", "Angkot 19", "Ciroyom – Sarijadi", "Terminal Ciroyom", "Sarijadi", "Trayek resmi Dishub Kota Bandung via Arjuna – Sukajadi – Gegerkalong – Sarijadi."))
        add(angkot("ANG-20", "Angkot 20", "Ciroyom – Bumi Asri", "Terminal Ciroyom", "Bumi Asri", "Trayek resmi Dishub Kota Bandung via Rajawali – Sudirman – Gempol Sari."))
        add(angkot("ANG-21", "Angkot 21", "Ciroyom – Cikudapateuh", "Terminal Ciroyom", "Cikudapateuh", "Trayek resmi Dishub Kota Bandung via Kebon Jati – Otista – Lengkong – Cikudapateuh."))
        add(angkot("ANG-22", "Angkot 22", "Sederhana – Buahbatu", "Pasar Sederhana", "Buahbatu (Cipagalo)", "Trayek resmi Dishub Kota Bandung via Cipaganti – Wastukencana – Karapitan – Buahbatu."))
        add(angkot("ANG-23", "Angkot 23", "Sederhana – Cijerah", "Pasar Sederhana", "Cijerah", "Trayek resmi Dishub Kota Bandung via Pasteur – Pasirkaliki – Rajawali – Cijerah."))
        add(angkot("ANG-24", "Angkot 24", "Sederhana – Cimindi", "Pasar Sederhana", "Cimindi", "Trayek resmi Dishub Kota Bandung via Sukajadi – Surya Sumantri – Gunung Batu – Cimindi."))
        add(angkot("ANG-25", "Angkot 25", "Ciwastra – Ujungberung", "Ciwastra", "Alun-Alun Ujungberung", "Trayek resmi Dishub Kota Bandung via Margacinta – Soekarno-Hatta – Rumah Sakit – Ujungberung."))
        add(angkot("ANG-26", "Angkot 26", "Cisitu – Tegallega", "Cisitu (Dago)", "Tegallega", "Trayek resmi Dishub Kota Bandung via Siliwangi – Cihampelas – Wastukencana – Astana Anyar."))
        add(angkot("ANG-27", "Angkot 27", "Cijerah – Ciwastra", "Cijerah", "Ciwastra", "Trayek resmi Dishub Kota Bandung via Soekarno-Hatta – Leuwi Panjang – Buahbatu."))
        add(angkot("ANG-28", "Angkot 28", "Elang – Gedebage – Ujungberung", "Sub-Terminal Elang", "Alun-Alun Ujungberung", "Trayek resmi Dishub Kota Bandung via Soekarno-Hatta – Gedebage – Cinambo."))
        add(angkot("ANG-30", "Angkot 30", "Elang – Melong Asih", "Sub-Terminal Elang", "Melong Asih", "Trayek resmi Dishub Kota Bandung via Rajawali Barat – Cijerah – Melong."))
        add(angkot("ANG-31", "Angkot 31", "Antapani – Ciroyom", "Terminal Antapani", "Terminal Ciroyom", "Trayek resmi Dishub Kota Bandung via Jakarta – Supratman – Diponegoro – Pasteur – Ciroyom."))
        add(angkot("ANG-32", "Angkot 32", "Cicadas – Elang", "Cicadas", "Sub-Terminal Elang", "Trayek resmi Dishub Kota Bandung via Ahmad Yani – Asia Afrika – Sudirman – Rajawali."))
        add(angkot("ANG-33", "Angkot 33", "Sekemirung – Panyileukan", "Sekemirung", "Panyileukan", "Trayek resmi Dishub Kota Bandung via Cigadung – Pahlawan – Cicaheum – AH Nasution."))
        add(angkot("ANG-34", "Angkot 34", "Sadang Serang – Caringin", "Terminal Sadang Serang", "Pasar Induk Caringin", "Trayek resmi Dishub Kota Bandung via Dipatiukur – Dago – Merdeka – Pasirkoja – Kopo."))
        add(angkot("ANG-35", "Angkot 35", "Cibaduyut – Karang Setra", "Terminal Cibaduyut", "Karang Setra", "Trayek resmi Dishub Kota Bandung via Leuwi Panjang – Kopo – Pasirkaliki – Sukajadi."))

        // 3. KERETA API ANTARKOTA (PT KAI DAOP 2 BANDUNG: STASIUN BANDUNG & KIARACONDONG)
        add(train("KAI-BD-GMR", "KA Antarkota · BD–GMR", "Bandung (BD) – Gambir (Jakarta)", "Stasiun Bandung (BD)", "Stasiun Gambir (GMR)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota koridor Bandung–Jakarta (Argo Parahyangan, Papandayan, Pangandaran) via Purwakarta – Cikampek. Cek jadwal Gapeka & tiket resmi di aplikasi Access by KAI."))
        add(train("KAI-BD-SGU", "KA Antarkota · BD–SGU", "Bandung (BD) – Surabaya Gubeng", "Stasiun Bandung (BD)", "Stasiun Surabaya Gubeng (SGU)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota koridor selatan Jawa (Argo Wilis, Turangga, Mutiara Selatan) via Tasikmalaya – Kroya – Yogyakarta – Solo Balapan – Madiun. Cek jadwal resmi di Access by KAI."))
        add(train("KAI-BD-SLO", "KA Antarkota · BD/KAC–SLO", "Bandung / Kiaracondong – Solo Balapan", "Stasiun Bandung (BD) & Kiaracondong (KAC)", "Stasiun Solo Balapan (SLO)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota (KA Lodaya) berhenti di Stasiun Bandung (BD) dan Stasiun Kiaracondong (KAC) menuju Tasikmalaya – Banjar – Kroya – Yogyakarta – Solo Balapan."))
        add(train("KAI-BD-ML", "KA Antarkota · BD/KAC–ML", "Bandung / Kiaracondong – Malang", "Stasiun Bandung (BD) & Kiaracondong (KAC)", "Stasiun Malang (ML)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota (KA Malabar) melayani keberangkatan dari Stasiun Bandung (BD) dan Stasiun Kiaracondong (KAC) menuju Yogyakarta – Solo – Madiun – Blitar – Malang."))
        add(train("KAI-BD-SMT", "KA Antarkota · BD–SMT", "Bandung (BD) – Semarang Tawang", "Stasiun Bandung (BD)", "Stasiun Semarang Tawang Bank Jateng (SMT)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota lintas utara (KA Harina & KA Ciremai) dari Stasiun Bandung (BD) via Cikampek – Cirebon – Tegal – Pekalongan – Semarang Tawang."))
        add(train("KAI-BD-PWT", "KA Antarkota · BD–PWT", "Bandung (BD) – Purwokerto", "Stasiun Bandung (BD)", "Stasiun Purwokerto (PWT)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota (KA Baturraden Ekspres) dari Stasiun Bandung (BD) via Cikampek – Cirebon – Bumiayu – Purwokerto."))
        add(train("KAI-BD-BJR", "KA Antarkota · BD/KAC–BJR", "Bandung / Kiaracondong – Garut & Banjar", "Stasiun Bandung (BD) & Kiaracondong (KAC)", "Stasiun Garut / Stasiun Banjar", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota lintas Priangan Timur (KA Papandayan, Pangandaran, Cikuray) melayani naik/turun penumpang di Stasiun Bandung (BD) dan Stasiun Kiaracondong (KAC)."))
        add(train("KAI-KAC-BL", "KA Antarkota · KAC–BL", "Kiaracondong (KAC) – Blitar", "Stasiun Kiaracondong (KAC)", "Stasiun Blitar (BL)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota Ekonomi (KA Kahuripan) berangkat dari Stasiun Kiaracondong (KAC) menuju Tasikmalaya – Lempuyangan – Purwosari – Madiun – Kediri – Blitar."))
        add(train("KAI-KAC-SGU", "KA Antarkota · KAC–SGU", "Kiaracondong (KAC) – Surabaya Gubeng", "Stasiun Kiaracondong (KAC)", "Stasiun Surabaya Gubeng (SGU)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota Ekonomi (KA Pasundan) berangkat dari Stasiun Kiaracondong (KAC) menuju Tasikmalaya – Lempuyangan – Purwosari – Madiun – Jombang – Surabaya Gubeng."))
        add(train("KAI-KAC-KTA", "KA Antarkota · KAC–KTA", "Kiaracondong (KAC) – Kutoarjo", "Stasiun Kiaracondong (KAC)", "Stasiun Kutoarjo (KTA)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota Ekonomi (KA Kutojaya Selatan) berangkat dari Stasiun Kiaracondong (KAC) menuju Tasikmalaya – Banjar – Sidareja – Kroya – Gombong – Kutoarjo."))
        add(train("KAI-KAC-PSE", "KA Antarkota · KAC–PSE", "Kiaracondong (KAC) – Purwokerto / Pasar Senen", "Stasiun Kiaracondong (KAC)", "Stasiun Purwokerto (PWT) / Pasar Senen (PSE)", "PT KAI Daop 2 Bandung", "Layanan KA Antarkota Ekonomi (KA Serayu) melayani Stasiun Kiaracondong (KAC) arah timur (Tasikmalaya – Kroya – Purwokerto) dan arah barat (Purwakarta – Cikampek – Pasar Senen)."))
    }

    val SOURCED_STOPS: List<Stop> = listOf(
        Stop("STN-BD", "Stasiun Bandung (BD) — KA Antarkota", -6.9126, 107.6024, "Jl. Kebon Kawung No. 43, Pasirkaliki, Kec. Cicendo, Kota Bandung", "KAI Antarkota (BD), TMB K5, TMB F1, Angkot 09, Angkot 10, Angkot 11A, Angkot 11B, Angkot 12, Angkot 13, Angkot 14", true, "official", "PT KAI Daop 2 Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("STN-KAC", "Stasiun Kiaracondong (KAC) — KA Antarkota", -6.9250, 107.6462, "Jl. Jembatan Opat, Kebonjayanti, Kec. Kiaracondong, Kota Bandung", "KAI Antarkota (KAC), MJT FD1, Angkot 01A, Angkot 01B, Angkot 07, Angkot 08, Angkot 32", true, "official", "PT KAI Daop 2 Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-LWP", "Terminal Leuwipanjang", -6.9458, 107.5950, "Jl. Soekarno-Hatta No. 205, Situsaeur, Kec. Bojongloa Kidul, Kota Bandung", "TMB K4, MJT 1, MJT 4, MJT 6, Angkot 08, Angkot 27, Angkot 35", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-CCH", "Terminal Cicaheum", -6.9016, 107.6562, "Jl. Jend. Ahmad Yani No. 892, Cicaheum, Kec. Kiaracondong, Kota Bandung", "TMB K2, TMB K3, Angkot 01A, Angkot 01B, Angkot 05, Angkot 06, Angkot 07, Angkot 08, Angkot 18, Angkot 33", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-STH", "Terminal Stasiun Hall", -6.9145, 107.6033, "Jl. Stasiun Timur, Kebon Jeruk, Kec. Andir, Kota Bandung", "TMB K5, TMB F1, Angkot 09, Angkot 10, Angkot 11A, Angkot 11B, Angkot 12, Angkot 13, Angkot 14", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("HLT-ALU", "Halte Alun-Alun Bandung", -6.9218, 107.6071, "Jl. Asia Afrika, Balonggede, Kec. Regol, Kota Bandung", "TMB K2, MJT 2, Angkot 01B, Angkot 12, Angkot 32", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-DGO", "Terminal Dago", -6.8679, 107.6190, "Jl. Ir. H. Juanda No. 358, Dago, Kec. Coblong, Kota Bandung", "MJT 4, Angkot 02, Angkot 09, Angkot 16, Angkot 17, Angkot 34", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-LDG", "Terminal Ledeng", -6.8594, 107.5947, "Jl. Dr. Setiabudi No. 235, Isola, Kec. Sukasari, Kota Bandung", "Angkot 03, Angkot 05, Angkot 15", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-CRY", "Terminal Ciroyom", -6.9122, 107.5882, "Jl. Ciroyom, Dungus Cariang, Kec. Andir, Kota Bandung", "Angkot 06, Angkot 19, Angkot 20, Angkot 21, Angkot 31", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01"),
        Stop("TRM-ATP", "Terminal Antapani", -6.9149, 107.6612, "Jl. Terusan Jakarta, Antapani Tengah, Kec. Antapani, Kota Bandung", "TMB K4, TMB K5, Angkot 31", true, "official", "Dinas Perhubungan Kota Bandung & OpenStreetMap", true, "2026-12-01")
    )

    private fun bus(
        id: String, code: String, name: String, origin: String, destination: String,
        operator: String, fare: Int, hours: String, color: String, status: String,
        source: String, note: String
    ) = Route(
        id = id,
        code = code,
        name = name,
        origin = origin,
        destination = destination,
        operator = operator,
        fare = fare,
        operatingHours = hours,
        headwayMinutes = 0,
        colorHex = color,
        stopsCount = 0,
        isActive = true,
        description = note,
        dataStatus = status,
        source = source,
        verifiedAt = "2026-12-01"
    )

    private fun angkot(
        id: String, code: String, name: String, origin: String, destination: String,
        note: String
    ) = Route(
        id = id,
        code = code,
        name = name,
        origin = origin,
        destination = destination,
        operator = "Angkot Bandung",
        fare = 0,
        operatingHours = "05:00–21:00 (operasional umum)",
        headwayMinutes = 0,
        colorHex = "#38BDF8",
        stopsCount = 0,
        isActive = true,
        description = "$note Tarif mengikuti ketentuan jarak Perwal Kota Bandung.",
        dataStatus = "official",
        source = "Dinas Perhubungan Kota Bandung",
        verifiedAt = "2026-12-01"
    )

    private fun train(
        id: String, code: String, name: String, origin: String, destination: String,
        operator: String, note: String
    ) = Route(
        id = id,
        code = code,
        name = name,
        origin = origin,
        destination = destination,
        operator = operator,
        fare = 0,
        operatingHours = "Sesuai Gapeka PT KAI (Access by KAI)",
        headwayMinutes = 0,
        colorHex = "#F59E0B",
        stopsCount = 0,
        isActive = true,
        description = note,
        dataStatus = "official",
        source = "PT KAI Daop 2 Bandung (kai.id)",
        verifiedAt = "2026-12-01"
    )
}