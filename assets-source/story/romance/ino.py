"""Romance dialogue: ino (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Dur bakalım... Dükkânın önünden öyle dalgın geçtin ki çakranı duymadan edemedim.', "Hold on... You walked past the shop so lost in thought that I couldn't help noticing your chakra."),
        ("Ben Ino Yamanaka. Konoha'nın en iyi çiçekçisi ve biraz da zihin ustası sayılırım.", "I'm Ino Yamanaka. Konoha's best florist, and something of a mind-arts specialist."),
        ('Yüzün yabancı, ama bakışların eski bir savaşı taşıyor. Hangi çiçeği arıyorsun, yabancı?', 'Your face is unfamiliar, yet your eyes carry an old war. Which flower are you looking for, stranger?'),
    ],
    'meet_c_warm': ('Adım %name%. Çiçeklerden pek anlamam ama vitrinin içimi açtı.', "I'm %name%. I don't know much about flowers, but your shop brightened my day."),
    'meet_c_play': ('Ben %name%. Doğrusu çiçeklere değil, dükkânın sahibine bakakaldım.', "I'm %name%. Honestly, it wasn't the flowers that caught my eye—it was the florist."),
    'meet_c_cold': ('Adım %name%. Sadece yolum buradan geçiyordu, oyalanmayacağım.', "I'm %name%. Just passing through. I won't take up your time."),
    'meet_r_warm': ('Hoş geldin %name%. Çiçekler gibi insanlar da doğru ilgiyi görünce açılır, göreceksin.', "Welcome, %name%. Like flowers, people open up with the right care—you'll see."),
    'meet_r_play': ('Hah, açık sözlüsün demek! Bakalım sözlerin kadar kalbin de cesur mu, %name%.', "Hah, bold and honest! Let's see if your heart is as brave as your lines, %name%."),
    'meet_r_cold': ("Pekâlâ, aceleci bey. Ama bu soğuk duvarların arkasını bir Yamanaka'dan saklamak zordur.", "Alright then, Mr. Hurry. Though hiding behind cold walls from a Yamanaka isn't easy."),
    'greet_met': ('Hey %name%! Tam zamanında geldin, yeni demetleri yeni ayırıyordum.', 'Hey, %name%! Right on time—I was just sorting out the fresh stems.'),
    'greet_dating': ('Sonunda göründün, %name%. Seni düşünürken elindeki buketi neredeyse yanlış bağlayacaktım.', 'There you are, %name%. I was thinking about you and nearly tied the wrong ribbon.'),
    'greet_married': ('Hoş geldin hayatım. Bugün omuzların biraz yorgun görünüyor, gel biraz nefes al.', 'Welcome home, love. Your shoulders look a little heavy today—come take a breath.'),
    'greet_cold': ('Yine mi sen? Havayı boşa ağırlaştırıyorsun, lütfen çiçeklerin önünden çekil.', "You again? You're souring the air—please step away from the flowers."),
    'chat_a': [
        ('Dükkândaki her çiçeğin bir dili vardır. Mor soğan çiçeği sonsuz sabrı anlatır mesela.', 'Every flower in this shop has a language. Allium, for instance, speaks of endless patience.'),
        ('İnsanlar duygularını söyleyemediğinde bana gelir; ben de onların yerine doğru buketi seçerim.', "When people can't put feelings into words, they come to me to pick the right bouquet."),
    ],
    'chat_b': [
        ("Konoha'nın algı ağında görev yaparken birinin yalan söylediğini sesinden önce nabzından anlardım.", "Working in Konoha's sensory unit taught me to catch a lie in someone's pulse before their voice."),
        ('Senin zihninde sis var %name%, ama niyetin göründüğü kadar karanlık değil.', "There's a fog in your mind, %name%, yet your heart isn't as dark as you let on."),
    ],
    'chat_c': [
        ('Savaştan sonra babamın koltuğu gibi bu dükkân da bana kaldı. İlk başlarda kokular bile ağır geliyordu.', "After the war, both my father's post and this shop fell to me. At first, even the scent hurt."),
        ('Ama Asuma hocam ve babam hayatın sürmesini isterdi. Şimdi her tomurcukta biraz umut görüyorum.', 'Still, Asuma-sensei and my dad wanted life to go on. Now I see a bit of hope in every bud.'),
    ],
    'flirt_a': [
        ('Vay, bunu hiç çekinmeden söyledin ha? Kalbinin hızlandığını algılayabiliyorum ama.', "Whoa, you really don't hold back, do you? I can sense your pulse speeding up, though."),
        ('Hoşuma gitmedi desem yalan olur. Hadi, bugünlük bir iltifat daha hakkın var.', "I'd be lying if I said I didn't like it. Go on, you've earned one more compliment today."),
    ],
    'flirt_b': [
        ('Bana çiçeklerle yarışacak sözler söylüyorsun ama ben kolay solmam, haberin olsun.', "You're throwing lines sweeter than my blooms, just know I don't wilt easily."),
        ('Gerçi... senin yanında yanaklarımın kızarmasına engel olamıyorum galiba.', "Still... I don't think I can stop myself from blushing around you."),
    ],
    'confess_you': ('Ino, senin yanında geçmişin sisini unutuyorum. Benimle olur musun?', 'Ino, around you the fog of my past fades. Will you be with me?'),
    'confess': [
        ('Haha... Az önce tüm köyün içinde zihnimi susturan tek şeyi söyledin.', 'Haha... You just said the one thing that silenced every thought in my head.'),
        ('Seninle yürürken ne maske takmam gerekiyor ne de birini okumaya çalışmam.', "With you, I don't have to put on a front or read between the lines."),
        ('Tamam, %name%. Elimi sıkı tut, çünkü bu kalbi bir kez açtım mı kolay bırakmam.', "Yes, %name%. Hold my hand tight, because once I give my heart, I don't let go."),
    ],
    'propose_you': ('Kalan bütün günlerimi ve hatıralarımı seninle kurmak istiyorum, Ino. Benimle evlenir misin?', 'I want to build all my remaining days and memories with you, Ino. Will you marry me?'),
    'propose': [
        ('Yüzüğü görünce bir an nefesim kesildi... Bunu gerçekten ciddi söylüyorsun, değil mi?', "Seeing that ring took my breath away... You really mean this, don't you?"),
        ('Yüzünde geçmişin izleri olsa da, ben geleceğimi sadece senin gözlerinde görüyorum.', 'Even with the scars of the past, the only future I want is right in your eyes.'),
        ('Evet, %name%! Gelin buketimi şimdiden en güzel çiçeklerden bağlayacağım.', "Yes, %name%! I'm already going to tie my wedding bouquet from the finest blooms."),
    ],
    'wedding': [
        ('Yamanaka çiçek dükkânının arka bahçesi beyaz zambaklar ve fenerlerle süslenmiş; rüzgârda hafif bir lavanta kokusu dolaşıyor.', 'The garden behind the Yamanaka flower shop is dressed in white lilies and lanterns, carrying a soft scent of lavender on the breeze.'),
        ('Az sayıdaki dostların gülümseyen bakışları arasında Ino, elinde kendi bağladığı buketle yanına yürüyor.', 'Under the warm smiles of a few close friends, Ino walks up beside you holding the bouquet she tied herself.'),
        ('Unuttuğun her anın yerine yenilerini dikeceğim, %name%. Ne fırtına çıkarsa çıksın kökümüz bir.', "For every memory you lost, I'll plant new ones beside you, %name%. No matter the storm, our roots are one."),
    ],
    'dark_stay': [
        ('Algı ağındaki raporları okudum... Yanan köylerin ardındaki çakrayı inkâr etme, seni tanıyorum.', "I read the sensory unit's reports... Don't deny the chakra behind those burning villages—I know yours."),
        ("Kalbim paramparça, %name%. Konoha'ya ve sevdiklerime bunu yapman beni kahrediyor.", 'My heart is breaking, %name%. Watching you turn on Konoha and everyone I love tears me apart.'),
        ('Yine de seni karanlığa tek başına bırakamam. Yanında kalacağım; gerekirse seni kendinden kurtarana dek.', "Even so, I can't leave you alone in the dark. I'll stay—until I pull you back from yourself, if I have to."),
    ],
    'dark_reject': [
        ('Bunca zaman gözümün içine bakıp durdun... Beş köye ateş salan o karanlığı nasıl sakladın?', 'All this time you looked me in the eye... How did you hide the darkness setting five villages ablaze?'),
        ("Ben bir Yamanaka'yım, yalanların kokusunu alırım! Bu ellerin yaktığı yuvaların yanında duramam.", "I'm a Yamanaka—I can smell a lie a mile away! I won't stand beside hands that burn people's homes."),
        ('Arkamı dönüyorum %name%. Bir daha karşıma çıkarsan seni durdurmak için hiç çekinmem!', "I'm walking away, %name%. If you cross my path again, I won't hesitate to stop you!"),
    ],
    'dark_c_kill': ('Sırtını dönmeden önce onu durdur.', 'Strike before she turns away.'),
    'dark_c_leave': ('Elini indir ve gitmesine izin ver.', 'Lower your hand and let her go.'),
    'dark_kill': [
        ('Geri adım atmıyorsun; çeliğin rüzgârı bile uyarmadan anında karnından geçiyor.', "You don't hesitate; your blade cuts cleanly through her stomach before the wind can warn her."),
        ("Ino'nun nefesi bir anda kesiliyor, dizlerinin bağı çözülüp taşların üstüne yığılıyor.", "Ino's breath catches at once, her knees give out, and she collapses onto the stone."),
    ],
    'dark_kill_last': ('Keşke... çakranı hiç... okumasaydım...', "I wish... I'd never... read your chakra..."),
    'dark_leave': [
        ('Bunun hesabını eninde sonunda vereceksin, %name%. Çiçekler bile bu külü affetmeyecek.', "You'll answer for this sooner or later, %name%. Not even the flowers will forgive these ashes."),
        ('Ino son bir kez omzunun üzerinden bakıyor, sonra karanlığın içinde gözden kayboluyor.', 'Ino glances over her shoulder one last time, then vanishes into the dark.'),
    ],
    'gift_love': ('Bu benim en sevdiğim çiçek! Anlamını da biliyorsan kalbimi fena kazandın demektir.', "This is my absolute favorite flower! If you know what it means too, you've really won me over."),
    'gift_like': ('Aa, ne ince bir düşünce! Tazeliğine bakılırsa bunu özenle seçmişsin.', 'Oh, how thoughtful! Judging by how fresh it is, you picked this with care.'),
    'gift_neutral': ('Teşekkürler %name%, bazen en sade hediyeler bile günü güzelleştirir.', 'Thanks, %name%—sometimes even the simplest gift brightens up the day.'),
    'gift_dislike': ('Iyy, ciddi misin? Bir çiçekçiye bunu getirmek hiç yakışmadı, geri al şunu.', 'Ew, are you serious? Bringing this to a florist is just wrong—take it back.'),
    'gift_bouquet': ('Sekiz farklı çiçek... Bütün dilleriyle aynı şeyi söylüyorlar. Bunu ömrümce saklayacağım!', "Eight different blooms... In every language, they're saying the same thing. I'll treasure this forever!"),
    'gift_wait': ('Bugünlük hediyeni aldım zaten, %name%. Yarın yine gel, acelemiz yok.', "You already gave me something today, %name%. Come back tomorrow—there's no rush."),
    'follow': ('Tabii! Çiçeklere bir göz kulak olan çıkar, ben de senin yanında yürürüm.', 'Of course! Someone can watch the shop while I walk beside you.'),
    'stay': ('Tamam, dükkânın oralarda bekliyorum. Kendine dikkat et, çabuk dön.', "Alright, I'll wait around the shop. Take care of yourself and come back soon."),
    'hurt': ('Ne yapıyorsun sen?! Aklını mı kaçırdın, dur!', "What do you think you're doing?! Have you lost your mind—stop!"),
    'q1_ask': [
        ('Tam zamanında geldin, %name%! Bana 3 Kum Gülü getirir misin? Dükkâna özel bir sipariş geldi.', "Perfect timing, %name%! Can you bring me 3 Sand Roses? I've got a special order at the shop."),
        ('Bir kadın, aylardır görevde olan kardeşine “Burada seni bekleyen biri var” demek istiyor. Kum Gülü tam ona göre.', "A woman wants to tell her brother, who's been away on a mission for months, that someone's waiting for him. Sand Roses are perfect."),
    ],
    'q1_done': [
        ('Üçü de sapasağlam! Hadi, kurdeleyi tut. Bu buketi birlikte bağlayacağız.', "All three in perfect shape! Here, hold the ribbon. We're tying this bouquet together."),
        ('Kum Gülü, “En zor günlerde bile dayan” der. Kartına da “Dönünce çay hazır” yazalım. Kardeşi gerisini anlar.', "A Sand Rose says, “Hang in there, even on the worst days.” On the card we'll write, “Tea when you get back.” He'll get it."),
        ('Sen de bir gün uzun bir göreve çıkarsan çayın benden, %name%. Hadi, kurdeleyi ver de yüzüme öyle bakma!', "If you ever go on a long mission, tea's on me, %name%. Now hand me that ribbon and quit looking at me like that!"),
    ],
    'q2_ask': [
        ('%name%, üç kaçak ninja! Hemen şurada, dibimizdeler!', '%name%, three rogue ninja! Right there, on top of us!'),
        ("Birini Zihin Transferi Tekniği'yle ben tutacağım. Bedenimi kolla, sonra üçünü de indir. Hadi, birlikte!", "I'll take over one with Mind Body Switch. Cover my body, then take down all three. Come on, we've got this!"),
    ],
    'q2_done': [
        ('Gördün mü? Birinin bedenine girip kunaisini düşürttüm. Sen de fırsatı kaçırmadın, üçünü de indirdin!', 'Did you see that? I took over one of them and made him drop his kunai. You saw your opening and took down all three!'),
        ("Ino-Shika-Cho alışkanlığı. Ben bedenimden çıkar çıkmaz Shikamaru'yla Chōji arkamı kollar. Sen de bir an bile tereddüt etmedin.", "Old Ino-Shika-Cho habit. The second I leave my body, Shikamaru and Choji have my back. You didn't hesitate either."),
        ('Yalnız ilk hamle benimdi, unutma! Ama bir daha olsa yine seni yanıma alırım, %name%.', "First move was mine, though. Remember that! Still, I'd pick you to fight beside me again, %name%."),
    ],
    'q3_ask': [
        ('Gece olunca yanıma gel, %name%. Asuma hocamın mezarına gideceğim. Bu sefer benimle gelir misin?', "Come talk to me after dark, %name%. I'm visiting Asuma-sensei's grave. Will you come with me this time?"),
        ('Çiçeklerini ayırdım bile. Gündüz dükkânda sesim hiç kesilmez ya... Oraya tek başıma gidince ne diyeceğimi bilemiyorum.', "I've already set his flowers aside. You know how I talk all day at the shop? When I go there alone, I can't find the words."),
    ],
    'q3_done': [
        ("Asuma hocam, bak ne getirdim. Her gelişimde çiçeklerini tazeliyorum. Shikamaru'yla Chōji'nin ne yaptığını da anlatıyorum.", 'Look what I brought, Asuma-sensei. I bring fresh flowers every time. I tell you what Shikamaru and Choji have been up to, too.'),
        ('Üçümüze birbirimize göz kulak olmayı o öğretti. Bütün gün dükkânda gülüp duruyorum... Kapıyı kapatınca onu ne kadar özlediğim çöküyor üstüme.', 'He taught the three of us to look after each other. I laugh all day at the shop... Then I lock up, and it hits me how much I miss him.'),
        ('Burada biraz daha kalalım mı, %name%? Elimi tutarsan anlatırım. Asuma hocam seni de tanısın.', "Can we stay a little longer, %name%? Hold my hand and I'll tell him about you, too. I'd like him to know you."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Üç Kum Gülü', 'Three Sand Roses'),
    'j1_story': ('Ino, görevdeki kardeşine moral vermek isteyen bir müşterisi için Kum Güllerinden bir buket hazırlıyor.', "Ino is making a bouquet of Sand Roses for a customer who wants to lift her brother's spirits while he's away on a mission."),
    'j1_goal': ("Ino'ya 3 Kum Gülü getir.", 'Bring Ino 3 Sand Roses.'),
    'j2_title': ('Arkamı Kolla', 'Watch My Back'),
    'j2_story': ('Ino, hemen yakınlarında üç kaçak ninja sezdi. Birini zihin tekniğiyle ele geçirirken %name% arkasını kollayacak.', "Ino sensed three rogue ninja nearby. She'll take over one with her mind jutsu while %name% watches her back."),
    'j2_goal': ('Yakındaki 3 kaçak ninjayı yen.', 'Defeat the 3 nearby rogue ninja.'),
    'j3_title': ('Geceye Ayrılan Çiçekler', 'Flowers After Dark'),
    'j3_story': ('Ino, Asuma hocasının mezarına taze çiçek bırakmak için geceyi bekliyor. Bu kez yanında %name% olsun istiyor.', "Ino is waiting until dark to leave fresh flowers at Asuma-sensei's grave. This time, she wants %name% by her side."),
    'j3_goal': ("Gece Ino'yla konuş.", 'Talk to Ino at night.'),
}
NEW = {
    'jealous': [
        ('Dur bakalım, %name%. Başka bir kadına kur yaptığını duydum.', 'Hold on, %name%. I heard you were flirting with another woman.'),
        ('O sözleri bir tek bana söylüyorsun sanmıştım... Canım yandı, haberin olsun.', 'I thought you only said those things to me... It hurt, just so you know.'),
        ('Hadi, gözümün içine bak. Ne olduğunu bir de senden duymak istiyorum.', 'Come on, look me in the eye. I want to hear what happened from you.'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Ino. Seni kırdım, telafi etmek istiyorum.', "I'm sorry, Ino. I hurt you, and I want to make it up to you."),
    'jealous_c_end': ('Ino, bence ayrılmamız en iyisi.', "Ino, I think it's best if we break up."),
    'forgive': [
        ('Tamam, %name%. Seni affediyorum... Gerçi içim hâlâ acıyor.', 'Alright, %name%. I forgive you... It still hurts, though.'),
        ('Yarın yine gel, olur mu? Ciddiysen burada olursun.', "Come back tomorrow, okay? If you mean it, you'll be here."),
    ],
    'leave': [
        ('Bir yanım elini tutmak istiyor hâlâ... Ama içim elvermiyor.', "Part of me still wants to hold your hand... But I just can't bring myself to."),
        ('Seni affedemiyorum, %name%. Burada bitirelim.', "I can't forgive you, %name%. Let's end it here."),
    ],
    'repair_done': [
        ('Sözünü tuttun, %name%. Dükkânı açtığımdan beri gözüm kapıdaydı.', "You kept your word, %name%. I've had my eye on the door since I opened the shop."),
        ('Hadi, gel yanıma. Elini tutmayı özledim.', 'Come on, come here. I missed holding your hand.'),
    ],
    'breakup_you': ('Ino, ayrılmak istiyorum. Bu ilişkiyi sürdüremiyorum.', "Ino, I want to break up. I can't keep this relationship going."),
    'breakup': [
        ('Bir an şaka yapıyorsun sandım... Yüzüne bakınca anladım.', 'For a second I thought you were joking... Then I saw your face.'),
        ('Pekâlâ, %name%. Biraz yalnız kalayım, olur mu?', 'Alright, %name%. Let me be alone for a bit, okay?'),
    ],
    'rival': [
        ('Aa, sevgilin mi var? Bana o iltifatları ederken söyleyebilirdin, %name%.', "Oh, you have a girlfriend? You could've told me when you were giving me all those compliments, %name%."),
        ('Hoşuma gitmişti, yalan yok... Ama bundan sonra aramızda mesafe olsun.', "I liked it, I'll admit... But let's keep our distance from now on."),
    ],
    'open_you': ('Ino, birlikte kalıp başka insanlarla da görüşmeye ne dersin?', 'Ino, what do you think about staying together and seeing other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Ben birlikteysek sadece ikimiz olalım isterim.', "No, %name%. If we're together, I want it to be just the two of us."),
        ('Bunu açıkça sorman iyi oldu. Ben açık ilişki istemiyorum.', "I'm glad you asked me straight out. I don't want an open relationship."),
    ],
    'gossip': ('Sevgilinin arkasından başkasına kur yaptığını duydum, %name%. Senden daha iyisini beklerdim.', "I heard you've been flirting with someone behind your girlfriend's back, %name%. I expected better from you."),
    'after': [
        ('Hadi, gözümün içine bak, %name%. Döndüğünden beri sesleniyorum, sanki beni duymuyorsun... ne oldu?', "Come on, look me in the eye, %name%. Ever since you got back, it's like you don't hear me when I call your name... what happened?"),
        ('Aklından geçeni tahmin etmeye çalışmaktan yoruldum. Hâlâ benimle olmak istiyor musun?', "I'm tired of trying to guess what's on your mind. Do you still want to be with me?"),
    ],
    'after_stay': [
        ('Tamam, %name%, ben de seni yanımda istiyorum. Bunu senden duymak iyi geldi.', 'All right, %name%, I want you by my side too. It felt good to hear you say it.'),
        ('Bir şeyleri kendine sakladığın belli, hayatım. Gel, bugün dükkânı erken kapatalım.', "I can tell you're keeping something to yourself, love. Come on, let's close the shop early today."),
    ],
}
