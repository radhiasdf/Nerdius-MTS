package com.nerdius.game.data.model

object TutorialData {
    fun createTutorialExpedition(): Expedition {
        val region1Questions = listOf(
            Question("1-1", "Di mana reaksi terang berlangsung?", listOf("Membran tilakoid", "Inti sel", "Sitoplasma", "Dinding sel"), 0, "Reaksi terang berlangsung pada membran tilakoid di kloroplas.", 1),
            Question("1-2", "Dari molekul apa oksigen pada fotosintesis berasal?", listOf("Karbon dioksida", "Air", "Glukosa", "ATP"), 1, "Pemecahan air pada reaksi terang melepaskan oksigen.", 1),
            Question("1-3", "Apa hasil reaksi terang yang digunakan oleh siklus Calvin?", listOf("Oksigen dan air", "Glukosa dan air", "ATP dan NADPH", "Nitrogen dan oksigen"), 2, "ATP menyediakan energi dan NADPH menyediakan elektron untuk siklus Calvin.", 1),
            Question("1-4", "Pigmen apa yang menangkap cahaya?", listOf("Klorofil", "Hemoglobin", "Melanin", "Keratin"), 0, "Klorofil menangkap energi cahaya di kloroplas.", 1),
            Question("1-5", "Apa fungsi ATP hasil reaksi terang?", listOf("Menyimpan gen", "Menyediakan energi untuk siklus Calvin", "Membentuk dinding sel", "Menghancurkan klorofil"), 1, "ATP menyediakan energi untuk siklus Calvin.", 1),
            Question("1-6", "Apa fungsi NADPH pada fotosintesis?", listOf("Mengangkut oksigen", "Menjadi pigmen", "Menyediakan elektron", "Membentuk inti sel"), 2, "NADPH membawa elektron untuk pembentukan senyawa organik.", 1),
            Question("1-7", "Apa yang dipecah ketika oksigen dilepaskan?", listOf("Air", "ATP", "Glukosa", "Karbon dioksida"), 0, "Pemecahan air melepaskan oksigen pada reaksi terang.", 1),
            Question("1-8", "Energi awal reaksi terang berasal dari apa?", listOf("Suara", "Cahaya", "Garam", "Nitrogen"), 1, "Energi cahaya ditangkap klorofil.", 1),
            Question("1-9", "Reaksi terang berlangsung di organel apa?", listOf("Inti sel", "Ribosom", "Kloroplas", "Lisosom"), 2, "Membran tilakoid berada di kloroplas.", 1),
            Question("1-10", "Mengapa reaksi terang mendukung siklus Calvin?", listOf("Menghasilkan ATP dan NADPH", "Menghilangkan semua air", "Mengubah inti menjadi kloroplas", "Menghentikan pembentukan gula"), 0, "ATP dan NADPH menyediakan energi dan elektron bagi siklus Calvin.", 1)
        )

        val region2Questions = listOf(
            Question("2-1", "Di mana siklus Calvin terjadi?", listOf("Stroma", "Membran sel", "Inti sel", "Mitokondria"), 0, "Siklus Calvin berlangsung di stroma kloroplas.", 1),
            Question("2-2", "Gas apa yang diikat pada siklus Calvin?", listOf("Oksigen", "Karbon dioksida", "Nitrogen", "Hidrogen"), 1, "Karbon dioksida menjadi sumber karbon untuk pembentukan gula.", 1),
            Question("2-3", "Enzim apa yang membantu fiksasi karbon?", listOf("Amilase", "Pepsin", "Rubisco", "Lipase"), 2, "Rubisco membantu mengikat karbon dioksida pada RuBP.", 1),
            Question("2-4", "Molekul apa yang menerima karbon dioksida?", listOf("RuBP", "Oksigen", "Klorofil", "Air"), 0, "Karbon dioksida diikat pada RuBP dengan bantuan Rubisco.", 1),
            Question("2-5", "Apa bahan pembentuk gula hasil siklus Calvin?", listOf("Nitrogen", "G3P", "Oksigen", "Klorofil"), 1, "G3P dapat digunakan untuk membentuk gula.", 1),
            Question("2-6", "Dari mana ATP untuk siklus Calvin berasal?", listOf("Dinding sel", "Pemecahan nitrogen", "Reaksi terang", "Inti sel"), 2, "Reaksi terang menyediakan ATP untuk siklus Calvin.", 1),
            Question("2-7", "Apa sumber elektron bagi siklus Calvin?", listOf("NADPH", "Oksigen", "RuBP saja", "Nitrogen"), 0, "NADPH menyediakan elektron untuk menghasilkan G3P.", 1),
            Question("2-8", "Mengapa RuBP diregenerasi?", listOf("Menghilangkan karbon", "Agar dapat menerima karbon dioksida lagi", "Membuat oksigen", "Menghentikan fotosintesis"), 1, "Regenerasi RuBP memungkinkan siklus terus mengikat karbon dioksida.", 1),
            Question("2-9", "Apa sumber karbon untuk pembentukan gula?", listOf("ATP", "Cahaya", "Karbon dioksida", "Oksigen"), 2, "Karbon dalam gula berasal dari karbon dioksida yang difiksasi.", 1),
            Question("2-10", "Apa peran utama Rubisco dalam materi ini?", listOf("Membantu fiksasi karbon", "Menangkap cahaya", "Memecah air", "Membentuk dinding sel"), 0, "Rubisco membantu pengikatan karbon dioksida pada RuBP.", 1)
        )

        val region3Questions = listOf(
            Question("3-1", "Bagaimana fotosintesis mengubah energi?", listOf("Cahaya menjadi energi kimia", "Panas menjadi bunyi", "Kimia menjadi cahaya", "Bunyi menjadi listrik"), 0, "Fotosintesis menyimpan energi cahaya dalam senyawa organik.", 1),
            Question("3-2", "Apakah tumbuhan melakukan respirasi sel?", listOf("Tidak pernah", "Ya", "Hanya setelah mati", "Hanya di bunga"), 1, "Tumbuhan melakukan respirasi untuk mendapatkan ATP dari senyawa organik.", 1),
            Question("3-3", "Apa fungsi utama ATP dalam sel?", listOf("Membentuk dinding sel saja", "Menyimpan informasi genetik", "Menyediakan energi untuk proses sel", "Menggantikan semua enzim"), 2, "ATP menyediakan energi untuk berbagai proses di dalam sel.", 1),
            Question("3-4", "Di mana energi cahaya disimpan setelah fotosintesis?", listOf("Senyawa organik", "Gelombang suara", "Nitrogen udara", "Inti atom"), 0, "Fotosintesis menyimpan energi sebagai energi kimia dalam senyawa organik.", 1),
            Question("3-5", "Apa fungsi respirasi sel?", listOf("Menangkap semua cahaya", "Melepaskan energi untuk membentuk ATP", "Menghapus informasi genetik", "Menghentikan metabolisme"), 1, "Respirasi melepaskan energi dari senyawa organik untuk menghasilkan ATP.", 1),
            Question("3-6", "Kapan tumbuhan dapat melakukan respirasi?", listOf("Hanya setelah mati", "Hanya saat berbunga", "Saat ada atau tidak ada cahaya", "Tidak pernah"), 2, "Respirasi tumbuhan juga berlangsung tanpa cahaya.", 1),
            Question("3-7", "Apa bentuk energi yang tersimpan dalam gula?", listOf("Energi kimia", "Energi bunyi", "Energi nuklir", "Energi magnet"), 0, "Gula adalah senyawa organik yang menyimpan energi kimia.", 1),
            Question("3-8", "Proses apa yang menyimpan energi cahaya?", listOf("Respirasi saja", "Fotosintesis", "Pencernaan saja", "Pembekuan"), 1, "Fotosintesis mengubah energi cahaya menjadi energi kimia.", 1),
            Question("3-9", "Dari bahan apa respirasi sel melepaskan energi?", listOf("Suara", "Cahaya saja", "Senyawa organik", "Pasir"), 2, "Respirasi melepaskan energi dari senyawa organik.", 1),
            Question("3-10", "Pernyataan mana sesuai materi?", listOf("Tumbuhan melakukan fotosintesis dan respirasi", "Tumbuhan tidak membutuhkan ATP", "Respirasi hanya dilakukan hewan", "Fotosintesis menghasilkan energi bunyi"), 0, "Tumbuhan menyimpan energi melalui fotosintesis dan memperoleh ATP melalui respirasi.", 1)
        )

        return Expedition(
            id = "tutorial",
            title = "Tutorial - Fotosintesis",
            file = "tutorial.pdf",
            progress = 0,
            regions = listOf(
                Region(
                    chapter = 1,
                    title = "Reaksi Terang",
                    summary = "Reaksi terang terjadi pada membran tilakoid kloroplas. Klorofil menangkap energi cahaya. Pemecahan air menghasilkan oksigen, sedangkan transfer elektron membantu membentuk ATP dan NADPH untuk siklus Calvin.",
                    material = "Reaksi terang terjadi pada membran tilakoid kloroplas. Klorofil menangkap energi cahaya. Pemecahan air menghasilkan oksigen, sedangkan transfer elektron membantu membentuk ATP dan NADPH untuk siklus Calvin.",
                    topics = listOf("Reaksi Terang"),
                    questions = 10,
                    enemies = 5,
                    questionBank = region1Questions
                ),
                Region(
                    chapter = 2,
                    title = "Siklus Calvin",
                    summary = "Siklus Calvin terjadi di stroma kloroplas. Rubisco membantu mengikat karbon dioksida pada RuBP. ATP dan NADPH dari reaksi terang digunakan untuk menghasilkan G3P, bahan pembentuk gula, serta meregenerasi RuBP.",
                    material = "Siklus Calvin terjadi di stroma kloroplas. Rubisco membantu mengikat karbon dioksida pada RuBP. ATP dan NADPH dari reaksi terang digunakan untuk menghasilkan G3P, bahan pembentuk gula, serta meregenerasi RuBP.",
                    topics = listOf("Siklus Calvin"),
                    questions = 10,
                    enemies = 5,
                    questionBank = region2Questions
                ),
                Region(
                    chapter = 3,
                    title = "Metabolisme",
                    summary = "Fotosintesis menyimpan energi cahaya sebagai energi kimia dalam senyawa organik. Respirasi sel melepaskan energi dari senyawa organik untuk membentuk ATP. Tumbuhan melakukan fotosintesis dan respirasi; respirasi juga berlangsung ketika tidak ada cahaya.",
                    material = "Fotosintesis menyimpan energi cahaya sebagai energi kimia dalam senyawa organik. Respirasi sel melepaskan energi dari senyawa organik untuk membentuk ATP. Tumbuhan melakukan fotosintesis dan respirasi; respirasi juga berlangsung ketika tidak ada cahaya.",
                    topics = listOf("Metabolisme"),
                    questions = 10,
                    enemies = 5,
                    questionBank = region3Questions
                )
            )
        )
    }
}
