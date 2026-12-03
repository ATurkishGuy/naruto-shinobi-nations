"""Romance dialogue: shizune (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Bir dakika, şu yaraların taze görünüyor. Kaşlarını çatma, sadece pansuman kontrolü yapıyorum.', "Hold on, those wounds look fresh. Don't frown, I'm just checking the bandages."),
        ("Ben Shizune, Konoha'dan şifacı ninjayım. Tsunade-sama'nın yanındaki bütün evraklardan da ben sorumluyum.", "I'm Shizune, a medical-nin from the Leaf. I also handle all the paperwork Tsunade-sama leaves behind."),
        ('Yüzün yabancı ama savaş yorgunluğunu tanırım. Kendini fazla zorlama, olur mu?', "Your face is unfamiliar, though I know war fatigue when I see it. Don't push yourself too hard, alright?"),
    ],
    'meet_c_warm': ('Merak etme, iyiyim. İlgilendiğin için teşekkürler, Shizune.', "Don't worry, I'm fine. Thank you for looking out for me, Shizune."),
    'meet_c_play': ('Bu kadar kibar bir şifacıyı görmeyeli uzun zaman oldu. Elim bir daha kesilirse sana gelirim.', "It's been a while since I met a medic this charming. Next time I scrape a hand, I'm coming to you."),
    'meet_c_cold': ('İyiyim. Birinin yaralarımı kontrol etmesine ihtiyacım yok.', "I'm fine. I don't need anyone fussing over my wounds."),
    'meet_r_warm': ('Bunu duyduğuma sevindim. Yine de bir şeye ihtiyacın olursa revir hep açık.', "I'm glad to hear that. Still, if you ever need anything, the clinic is always open."),
    'meet_r_play': ('Y-ya öyle mi? Yani şifacı olarak görevim bu tabii... Ama kendini bilerek yaralama sakın!', "O-oh, really? Well, it is my duty as a medic... Just don't go getting hurt on purpose!"),
    'meet_r_cold': ('Anlıyorum... Pekâlâ, zorlamam. Ama inatçılık yaraları iyileştirmez, bilmiş ol.', "I see... Alright, I won't push. Just know that stubbornness doesn't heal wounds."),
    'greet_met': ('Selam %name%! Biraz nefes alabildin mi bari? Bugün Tonton bile benden daha sakin.', 'Hi %name%! Have you caught your breath at all? Even Tonton is calmer than I am today.'),
    'greet_dating': ('Hoş geldin, %name%. Seni görünce bütün yorgunluğum bir anda dağılıyor sanki.', 'Welcome back, %name%. Seeing you makes all my exhaustion melt away at once.'),
    'greet_married': ('Evine hoş geldin, %name%. Senin için sıcak bir şeyler hazırladım, gel otur biraz.', 'Welcome home, %name%. I made something warm for you—come sit down for a bit.'),
    'greet_cold': ('Eğer acil bir yaran yoksa lütfen yoluma çıkma. Yapacak çok işim var.', 'Unless you have an urgent wound, please stay out of my way. I have plenty to do.'),
    'chat_a': [
        ('Tsunade-sama yine kumar masasına kaçıp bütün raporları bana bıraktı. Bazen ona gerçekten yetişemiyorum.', "Tsunade-sama slipped off to the gambling tables again and left all the reports to me. Sometimes I truly can't keep up."),
        ('Yine de o kadar yıl yollarda beraber gezdik ki... Ne kadar şikâyet etsem de yanından ayrılamam.', 'Still, after all those years traveling together... No matter how much I complain, I could never leave her side.'),
    ],
    'chat_b': [
        ('Tonton bugün yine mutfağa dalıp sebzeleri karıştırmış. Minicik domuz ama burnu her şeyi buluyor.', "Tonton snuck into the kitchen and rooted through the vegetables again. She's tiny, yet her nose finds everything."),
        ('Savaş günlerinden sonra onun böyle neşeyle koşuşturduğunu görmek içimi rahatlatıyor.', 'After the war days, seeing her trot around so cheerfully puts my heart at ease.'),
    ],
    'chat_c': [
        ('Zehir ve panzehir üstünde çalışırken ellerinin hiç titrememesi gerekir. Dayım Dan bana hep sabrı öğretirdi.', "When working with poisons and antidotes, your hands can't shake. My uncle Dan always taught me patience."),
        ('İnsan eskiden kaybettiklerini tamamen unutamıyor ama iyileştirdiğin her hayat biraz teselli oluyor.', 'You never quite forget the ones you lost, though every life you heal brings a little comfort.'),
    ],
    'flirt_a': [
        ('Dur bir saniye... Öyle birden gülümseyip iltifat edince nabzım şaşıyor, %name%!', 'Wait a second... When you smile and say things like that out of nowhere, my pulse skips, %name%!'),
        ('Ben insanları sakinleştirmekte iyiyimdir sanırdım ama sen işimi bayağı zorlaştırıyorsun.', "I thought I was good at keeping people calm, yet you're making my job rather difficult."),
    ],
    'flirt_b': [
        ('Ellerimin sıcak olduğunu mu söylüyorsun? Çakra kontrolü yüzünden hep öyledir... herhalde.', "You're saying my hands are warm? That's just from chakra control... I think."),
        ('Ama itiraf edeyim, elimi bırakmanı hiç istemedim.', "Though I'll admit, I didn't want you to let go at all."),
    ],
    'confess_you': ('Shizune, senin yanında huzur buluyorum. Hayatımı seninle paylaşmak istiyorum... Benimle çıkar mısın?', "Shizune, I find peace when I'm with you. I want to share my life with you... Will you go out with me?"),
    'confess': [
        ('%name%... Bunu benden duyacağını hiç sanmazdım, hep işlerin arasında kaybolup giderdim.', "%name%... I never thought I'd hear those words, always buried under work as I am."),
        ('Ama sen geldiğinden beri ilk kez yarını sadece görev listesi olarak görmüyorum.', "Yet since you came along, for the first time I don't see tomorrow as just a list of duties."),
        ('Evet, isterim. Hem de bütün kalbimle.', 'Yes, I would love to. With all my heart.'),
    ],
    'propose_you': ('Geçmişim bulanık olsa da geleceğim çok net, Shizune. Benimle evlenir misin?', 'My past may be blurred, yet my future is crystal clear, Shizune. Will you marry me?'),
    'propose': [
        ('Yüzük... Ellerim hiç ameliyatta titremezdi ama şu an durduramıyorum, %name%.', "A ring... My hands never shook in surgery, yet I can't keep them steady right now, %name%."),
        ('Savaş görmüş iki insanın da sıcak bir yuvaya hakkı var, değil mi?', "Two people who've seen war deserve a warm home too, don't we?"),
        ('Evet! Seninle evlenirim, seni asla yalnız bırakmam.', "Yes! I'll marry you, and I'll never leave you alone."),
    ],
    'wedding': [
        ("Konoha'nın arka şifa bahçesinde, şifalı otların kokusu ve asılı fenerlerin ışığı altında sade bir tören kurulur.", "In the Leaf's quiet herb garden, beneath hanging lanterns and the scent of healing herbs, a small ceremony is held."),
        ('Tonton kurdeleli sepetinden merakla bakar; birkaç eski dostun alkışı akşam rüzgârına karışır.', 'Tonton peers curiously from a ribboned basket, while the applause of a few close friends mingles with the evening breeze.'),
        ('İyi günde de yaralı günde de elini tutacağıma, kalbini her zaman iyileştireceğime söz veriyorum, %name%.', 'In good days and wounded ones alike, I vow to hold your hand and always mend your heart, %name%.'),
    ],
    'dark_stay': [
        ('Köylerin yandığını, adının savaşla anıldığını duydum... Kalbim paramparça, %name%.', 'I heard the villages are burning, that your name is spoken with war... My heart is breaking, %name%.'),
        ('Yaptıklarını asla onaylamıyorum, ellerindeki küle bakamıyorum bile. Ama seni karanlığın içinde tek başına da bırakamam.', "I will never condone what you've done; I can barely look at the ash on your hands. Yet I can't leave you alone in the dark either."),
        ('Yanında kalacağım. Bir gün durmayı seçtiğinde yaralarını saracak biri hâlâ burada olsun diye.', "I'll stay by your side. So that when you finally choose to stop, someone will still be here to mend your wounds."),
    ],
    'dark_reject': [
        ('Beş köye savaş mı açtın? Ben hayat kurtarmak için ömrümü verdim, senin yakıp yıkmanı izleyemem!', "You declared war on the five villages? I spent my life saving people—I can't watch you burn it all down!"),
        ('Tanıdığımı sandığım adam bu değildi. Gözlerimin içine bakıp nasıl devam ediyorsun?', "This isn't the man I thought I knew. How can you look me in the eye and keep going?"),
        ('Buradan öteye geçemezsin. Ne pahasına olursa olsun seni durduracağım!', "You're not going any further. I will stop you, whatever it takes!"),
    ],
    'dark_c_kill': ('Onu şimdi indir', 'Strike her down now'),
    'dark_c_leave': ('Gitmesine izin ver', 'Let her go'),
    'dark_kill': [
        ('Bir an bile tereddüt etmeden atılıyorsun; kılıcın göğsünün hemen altından karnına saplanıyor.', "You lunge without a moment's hesitation; your blade drives cleanly through her stomach."),
        ('Shizune nefesi kesilerek dizlerinin üstüne çöküyor, şifacı elleri yere düşüyor.', "Shizune's breath catches as she collapses to her knees, her healer's hands falling slack."),
    ],
    'dark_kill_last': ("Tonton'a... iyi bak... Keşke seni... iyileştirebilseydim...", 'Take care... of Tonton... I wish... I could have healed you...'),
    'dark_leave': [
        ('Bir gün bu karanlıktan uyandığında yanında kimse kalmamış olacak. Yolun açık olmasın.', 'When you finally wake from this darkness, no one will be left beside you. Farewell.'),
        ('Shizune acı dolu bir bakış atıp gecenin karanlığına karışarak hızla uzaklaşıyor.', 'Casting one pained glance back, Shizune turns and vanishes swiftly into the night.'),
    ],
    'gift_love': ('Bu taptaze! Hem Tonton bayılır hem ben, günümü bir anda güzelleştirdin!', 'This is so fresh! Both Tonton and I love these—you just made my whole day!'),
    'gift_like': ('Ne kadar düşüncelisin, çok teşekkür ederim. Tam da böyle bir şeye ihtiyacım vardı.', 'How thoughtful of you, thank you so much. This is just what I needed.'),
    'gift_neutral': ('Benim için mi getirdin? Sağ ol, işime yarayacaktır mutlaka.', "Did you bring this for me? Thank you, I'm sure it'll come in handy."),
    'gift_dislike': ('Iyy... Şey, şifacı olarak hijyene biraz dikkat ederim de... Bunu almasam daha iyi.', "Ugh... Well, as a medic I'm rather particular about hygiene... Better if I don't take this."),
    'gift_bouquet': ('Sekiz çeşit çiçek... Aralarında şifalı olanlar bile var! Çok güzel kokuyor, teşekkürler!', 'Eight different flowers... There are even medicinal ones in here! They smell lovely, thank you!'),
    'gift_wait': ('Bugün zaten hediye verdin, şımartma beni. Yarın yine uğrarsın, olur mu?', "You already gave me a gift today—don't spoil me. Drop by again tomorrow, alright?"),
    'follow': ("Tamam, Tonton'u da çantama atıp geliyorum. Yolda bir şey olursa hemen müdahale ederim!", "Alright, I'll tuck Tonton in my bag and come along. If anything happens on the road, I'll treat it right away!"),
    'stay': ('Anlaşıldı, burada nöbet tutar gibi beklerim. Kendine dikkat et, çabuk dön.', "Understood, I'll wait right here. Be careful out there and come back soon."),
    'hurt': ('Ah! Ne yapıyorsun sen?! Ben senin düşmanın değilim!', "Ah! What are you doing?! I'm not your enemy!"),
    'q1_ask': [
        ('Ah, %name%! Tsunade-sama raporları yine bana bıraktı. Tonton da havuçtan başka ne koysam kabını burnuyla itiyor.', 'Oh, %name%! Tsunade-sama left me with the reports again, and Tonton keeps nudging her bowl away unless I put carrots in it.'),
        ('Bana 12 havuç getirir misin? Şu raporu üçüncü kez baştan yazıyorum. Her homurdandığında hangi satırda kaldığımı unutuyorum.', "Could you bring me 12 carrots? I've started this report over three times. Every time she snorts, I lose my place."),
    ],
    'q1_done': [
        ('Tonton, dur! Hepsi senin, kimse elinden almayacak. Ay, şu kuyruğa bak!', "Tonton, slow down! They're all yours. Nobody's taking them away. Oh, look at that tail go!"),
        ('İnanır mısın, yemeye başlayınca ben de karnımın guruldadığını fark ettim.', 'Would you believe I only noticed my own stomach growling once she started eating?'),
        ('Biraz oturur musun, %name%? Sana da pirinç topu ayırayım. Tonton, seninkiler önünde!', "Will you sit with me a bit, %name%? I'll get you a rice ball too. Tonton, you've got yours!"),
    ],
    'q2_ask': [
        ('Tsunade-sama yarın raporları kendisi imzalayacakmış. Düşünebiliyor musun, yıllardır ilk kez bir gün izinliyim!', "Tsunade-sama says she'll sign the reports herself tomorrow. Can you believe it? My first day off in years!"),
        ('Şafakta şifalı ot bahçesine gelir misin, %name%? Güneşin doğuşunu seninle izlemek istiyorum. Çayı ben getiririm.', "Will you meet me in the herb garden at dawn, %name%? I'd like to watch the sunrise with you. I'll bring tea."),
    ],
    'q2_done': [
        ('Bak, güneş şu nanelere vurunca çiy nasıl parlıyor. Her sabah buradan geçiyorum. Bugüne kadar bir kere durup bakmamışım.', "Look at the dew on the mint now the sun's hit it. I walk past here every morning. This is the first time I've stopped to look."),
        ('Hı?.. Ben omzunda uyuyakalmışım. Çay da soğumuş! Niye uyandırmadın beni, %name%?', "Hm...? I fell asleep on your shoulder. And the tea's gone cold! Why didn't you wake me, %name%?"),
        ('Dur... Biraz daha böyle kalabilir miyiz? Çayı sonra ısıtırım.', 'Wait... Can we stay like this a little longer? I can warm the tea later.'),
    ],
    'q3_ask': [
        ('%name%, şunlara bak! Zehir örneklerimi çalan 3 kaçakçı bunlar. Panzehir hazırlamak için o şişelere ihtiyacım var!', '%name%, look! Those are the 3 smugglers who stole my poison samples. I need those vials to make antidotes!'),
        ("Üçü de üstümüze geliyor! Zehir Sisi'nden uzak dur, olur mu? Kolumda sakladığım iğneler de hazır. Yardım et, üçünü de durduralım!", "All three are coming at us! Stay clear of my Poison Mist, all right? I've got needles up my sleeve. Help me stop them!"),
    ],
    'q3_done': [
        ('Üçü de yerde. Şişeler de sağlam... Oh, iyi. Yarın revirde panzehir çalışmalarına devam edebilirim.', 'All three are down. And the vials are intact... Oh, good. I can get back to work on the antidotes tomorrow.'),
        ('Şimdi kolunu göster, %name%. İğnelerimin nereye gittiğini biliyorum. Yine de içim rahat etsin, olur mu?', 'Now let me see your arm, %name%. I know where my needles landed. Just humor me, all right?'),
        ('Tamam, bir şeyin yok. Elini... bir an daha tutabilir miyim? Şimdi titremeye başladı da benimki.', "All right, you're fine. Can I... hold your hand a little longer? Mine's just started shaking."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Havuç Krizi', 'The Carrot Crisis'),
    'j1_story': ("Tsunade-sama raporları Shizune'ye bırakmıştır. Tonton havuç dışında ağzına lokma koymayınca Shizune, %name%'den yardım ister.", 'Tsunade-sama has left the reports with Shizune. When Tonton refuses to eat anything but carrots, Shizune asks %name% for help.'),
    'j1_goal': ("Shizune'ye Tonton için 12 havuç getir.", 'Bring Shizune 12 carrots for Tonton.'),
    'j2_title': ('İlk İzin Günü', 'A Day Off at Last'),
    'j2_story': ('Shizune yıllar sonra ilk kez izin yapacaktır. Şifalı ot bahçesinde gün doğumunu %name% ile izlemek ister.', 'Shizune has her first day off in years. She wants to watch the sunrise in the herb garden with %name%.'),
    'j2_goal': ('Şafak sökerken Shizune ile konuş.', 'Talk to Shizune at dawn.'),
    'j3_title': ('Çalınan Örnekler', 'Stolen Samples'),
    'j3_story': ("Üç kaçakçı, Shizune'nin panzehir çalışmaları için kullandığı zehir örneklerini çalar. Şimdi Shizune ile %name%'nin üzerine gelirler.", "Three smugglers steal the poison samples Shizune uses to develop antidotes. Now they're coming straight for Shizune and %name%."),
    'j3_goal': ('Yakındaki 3 zehir kaçakçısını alt et.', 'Defeat the 3 nearby poison smugglers.'),
}
NEW = {
    'jealous': [
        ('%name%... Başka bir kadınla flört ettiğini duydum.', '%name%... I heard you were flirting with another woman.'),
        ('Önce yanlış anlamışlardır dedim. Sonra seni görünce ne diyeceğimi unuttum.', "At first I thought they'd misunderstood. Then I saw you and forgot what I was going to say."),
        ('Bir dakika... Gözlerime bakıp anlatır mısın, ne oldu?', 'Hold on... Can you look me in the eye and tell me what happened?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Shizune. Yaptığım yanlıştı.', "I'm sorry, Shizune. What I did was wrong."),
    'jealous_c_end': ('Shizune... Bence ayrılmalıyız.', 'Shizune... I think we should break up.'),
    'forgive': [
        ('Pekâlâ, %name%... Seni affediyorum. Biraz zamana ihtiyacım var.', 'Alright, %name%... I forgive you. I need a little time.'),
        ('Yarın revire uğra, olur mu? Gel de özründe samimi olduğunu göreyim.', 'Come by the clinic tomorrow, alright? Show me you meant what you said.'),
    ],
    'leave': [
        ('Keşke affedebilsem, %name%... Ama şu an elini tutmak bile canımı acıtıyor.', 'I wish I could forgive you, %name%... But right now, even holding your hand hurts.'),
        ('Burada bitirelim. Biraz yalnız kalayım, olur mu?', "Let's end it here. Let me be alone for a little while, alright?"),
    ],
    'repair_done': [
        ('Geldin... Sözünü tutacağını umuyordum, %name%.', "You came... I was hoping you'd keep your word, %name%."),
        ('Gel, elimi tut. Kaldığımız yerden devam edelim, olur mu?', "Come, take my hand. Let's pick up where we left off, alright?"),
    ],
    'breakup_you': ('Shizune... Ben artık bu ilişkiyi sürdürmek istemiyorum.', "Shizune... I don't want to stay in this relationship anymore."),
    'breakup': [
        ('A-anlıyorum... Bir dakika, nefesimi toparlayayım.', 'I-I understand... Give me a second to catch my breath.'),
        ('Pekâlâ, %name%. Kendine dikkat et, olur mu?', 'Alright, %name%. Take care of yourself, alright?'),
    ],
    'rival': [
        ('Sevgilin varmış, %name%... Bana öyle gülümserken bunu da söyleyebilirdin.', "I heard you have a girlfriend, %name%... You could've told me when you smiled at me like that."),
        ('Ben şimdi revire dönüyorum. Bir daha benimle öyle konuşma, lütfen.', "I'm going back to the clinic now. Please don't talk to me like that again."),
    ],
    'open_you': ('Shizune, açık ilişkiye ne dersin? İkimiz de başka insanlarla görüşebilsek?', 'Shizune, how would you feel about an open relationship? What if we could both see other people?'),
    'open_refuse': [
        ('Hayır, %name%. Ben bu ilişkide sadece ikimiz olalım istiyorum.', 'No, %name%. I want this relationship to be just the two of us.'),
        ('Sen başka türlü istiyorsan burada duralım. Bu konuda fikrim değişmez.', "If you want something different, let's stop here. I won't change my mind about this."),
    ],
    'gossip': ('%name%, sevgilinin arkasından biriyle flört ettiğini duydum... Umarım revirde duyduğum o saçma dedikodulardan biridir.', "%name%, I heard you were flirting with someone behind your girlfriend's back... I hope it's just another silly rumor I heard at the clinic."),
    'after': [
        ('%name%, döndüğünden beri ellerin buz gibi, bakışların da hep uzaklara dalıyor. Bir şey mi oldu?', '%name%, your hands have been ice-cold since you got back, and you keep staring into the distance. Did something happen?'),
        ('Sormadan içim rahat etmeyecek... Hâlâ benimle olmak istiyor musun?', "I won't be able to put my mind at ease unless I ask... Do you still want to be with me?"),
    ],
    'after_stay': [
        ('Ben de senin yanında kalmak istiyorum, %name%. Bunu söylediğin için teşekkür ederim.', 'I want to stay by your side too, %name%. Thank you for telling me.'),
        ('Söyleyemediğin bir şey var gibi... Gel, biraz otur da ellerini ısıtayım, olur mu?', "It seems like there's something you can't say... Come sit for a bit and let me warm your hands, all right?"),
    ],
}
