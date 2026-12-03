"""Romance dialogue: tsunade (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Elindeki şişeyi şöyle bir sallayıp sana kaşlarını çatarak bakıyor; yüzün yabancı ama duruşun tanıdık geliyor.', 'She gives the bottle in her hand a gentle swirl and eyes you with a furrowed brow; your face is unfamiliar, yet your stance rings a bell.'),
        ("Ben Beşinci Hokage Tsunade. Konoha'nın kapısından giren her eski savaşçıyı gözünden tanırım.", "I'm Tsunade, the Fifth Hokage. I can spot an old veteran walking through Konoha's gates a mile away."),
        ('Sert bir adama benziyorsun, %name%. Bakalım bir kadeh sakenin altında da o kadar dik durabilecek misin?', "You look like a tough one, %name%. Let's see if you still stand that tall after a cup of sake."),
    ],
    'meet_c_warm': ('Sizinle tanışmak onur, Leydi Tsunade. Bu köyün yükünü tek başınıza taşıdığınızı görebiliyorum.', "It's an honor, Lady Tsunade. I can see how much of this village's burden you carry alone."),
    'meet_c_play': ('Bana bir kadeh ısmarlarsanız kimin daha dik durduğunu seve seve test ederiz.', "Pour me a cup and I'll gladly put who stands taller to the test."),
    'meet_c_cold': ('İçki masası sohbetine vaktim yok, Hokage. Sadece yoluma bakıyorum.', "I don't have time for tavern talk, Hokage. I'm just passing through."),
    'meet_r_warm': ('Hm, ağzın laf yapıyor ama sözlerinde sahtelik yok. Hoşuma gitti, yabancı.', "Hm, smooth talker, yet there's no lie in your voice. I like that, stranger."),
    'meet_r_play': ('Hah! Cesaretini sevdim, %name%. Önce masadan sağ kalk da görelim!', "Hah! I like your nerve, %name%. Let's see if you make it off the table standing first!"),
    'meet_r_cold': ('İyi, yoluna git öyleyse. Ama benim sınırımda taşkınlık çıkarırsan kendini hastanede bulursun.', "Fine, go your own way then. Just cause trouble on my turf and you'll wake up in my clinic."),
    'greet_met': ('Yine mi sen, %name%? Evrak yığınından kafamı kaldırdığıma değecek bir haberin vardır umarım.', 'You again, %name%? Hope you brought something worth pulling me away from this mountain of paperwork.'),
    'greet_dating': ('Hah, tam da bir mola verecektim, %name%. Gel otur, bugün o suratsız danışmanlardan çok seni görmeye ihtiyacım var.', "Hah, I was just about to take a break, %name%. Sit down—I need your company way more than the elders' nagging today."),
    'greet_married': ('Hoş geldin, hayatım. Evraklar yine bitmedi ama sen kapıdan girince bütün yorgunluğum uçup gidiyor.', 'Welcome back, love. The paperwork never ends, though the moment you walk in, half the weight lifts off my shoulders.'),
    'greet_cold': ('Ne işin var burada? Sabrımı zorlayacaksan hiç konuşma daha iyi.', "What do you want here? If you're only going to test my patience, save your breath."),
    'chat_a': [
        ('Şizune yine bütün şişelerimi saklamış. Sanki Hokage olunca insanın boğazı kurumuyor!', 'Shizune hid all my bottles again. Like becoming Hokage suddenly stops a woman from getting thirsty!'),
        ('Yine de bir kadeh bulurum ben, merak etme. Eski kumarbazların her zaman gizli bir zulası vardır.', "Don't worry, I'll track down a cup anyway. An old gambler always keeps a hidden stash."),
    ],
    'chat_b': [
        ('Sakın benimle bahse girme, %name%. Nedense şansım ne zaman dönse ertesi gün köyde bir bela patlar.', 'Never bet against me, %name%. Whenever my luck actually turns, some disaster hits the village the next day.'),
        ('Ama seni görünce insanın bahis oynayası geliyor doğrusu. Belki de bu sefer şansım gerçekten değişmiştir.', 'Still, looking at you makes me want to place a wager anyway. Maybe my luck really has changed this time.'),
    ],
    'chat_c': [
        ('Gözlerindeki o eski savaş yorgunluğunu tanıyorum. Kaybettiklerinin ağırlığını hâlâ sırtında taşıyorsun.', "I recognize that old war-weariness in your eyes. You're still carrying the weight of everyone you lost."),
        ('Ben de yıllarca o acıdan kaçtım. Ama bir gün fark ediyorsun ki yaşayanlara tutunmadan iyileşemiyorsun.', "I ran from that pain for years too. Eventually you learn you can't heal without holding onto the living."),
    ],
    'flirt_a': [
        ("Vay canına, Beşinci Hokage'ye bu kadar rahat kur yapan pek az kişi gördüm!", 'Well now, not many people dare flirt that boldly with the Fifth Hokage!'),
        ('Yüzün kızarmıyor bile. Ya çok cesursun ya da ne istediğini iyi biliyorsun, %name%.', "You didn't even blink. Either you're fearless or you know exactly what you're doing, %name%."),
    ],
    'flirt_b': [
        ('Hmph, bu sözleri gençlere sakla diyeceğim ama... yalan yok, kulağa fena gelmiyor.', "Hmph, I ought to tell you to save those lines for someone younger, though... I won't lie, it sounds nice."),
        ('Biraz daha böyle bakarsan kadehimi düşüreceğim, haberin olsun.', "Keep looking at me like that and I'm going to drop my cup, just so you know."),
    ],
    'confess_you': ('Savaşlar ikimizden de çok şey aldı, Tsunade. Ama kalan hayatımı senin yanında yürüyerek geçirmek istiyorum.', 'War took plenty from both of us, Tsunade. Still, I want to spend the rest of my life walking beside you.'),
    'confess': [
        ("...Şimdi durup dururken bir Sannin'in kalbini böyle yerinden oynatmak da neyin nesi, %name%?", "...Pulling a stunt like that and making a Sannin's heart skip out of nowhere—what's the big idea, %name%?"),
        ('Yıllar önce bir daha kimseyi bu kadar yakınıma sokmamaya yemin etmiştim. Kaybetmekten ödüm kopuyordu.', "Years ago I swore I'd never let anyone get that close again. I was terrified of losing someone else."),
        ('Ama seninle bahse girmeye değer. Kabul ediyorum, sevgilim. Yeter ki beni yarı yolda bırakma.', "Still, you're a bet worth taking. I'm yours, sweetheart. Just promise you won't leave me behind."),
    ],
    'propose_you': ('Geçmişi değiştiremeyiz ama yarını birlikte kurabiliriz, Tsunade. Benimle evlenir misin?', "We can't change the past, but we can build tomorrow together, Tsunade. Will you marry me?"),
    'propose': [
        ('Sen aklını mı kaçırdın? Koca köyün önünde az kalsın ağlayacaktım, adam!', 'Have you lost your mind? You nearly made me cry right in front of the whole village, you fool!'),
        ('Bir zamanlar böyle bir yüzüğü bir daha asla takamayacağımı sanırdım. Ta ki senin inadın karşıma çıkana kadar.', "I used to think I'd never wear a ring like this again. Not until your stubborn heart walked into my life."),
        ('Evet, %name%. Bin kez evet. Bu sefer kazanan bahsi ben oynadım!', 'Yes, %name%. A thousand times yes. Looks like I finally placed the winning bet!'),
    ],
    'wedding': [
        ("Konoha'nın kiraz ağaçlarıyla çevrili sessiz Hokage terasında, sadece birkaç yakın dostun katıldığı sade bir masa kurulur.", "On the quiet Hokage terrace framed by Konoha's cherry blossoms, a small table is set before just a few close friends."),
        ('Kırmızı şakayıklar rüzgârda salınırken, Tsunade elindeki porselen kadehi indirip senin gözlerinin içine bakar.', 'As red petals drift in the breeze, Tsunade sets down her porcelain cup and looks straight into your eyes.'),
        ('Ne geçmişin gölgesi ne de yarının savaşı bizi ayıracak, %name%. Bugünden sonra ömrüm de kadehim de senindir.', "Neither past ghosts nor tomorrow's wars will part us, %name%. From today on, my life and my cup belong with you."),
    ],
    'dark_stay': [
        ('Beş köyü ateşe verdiğini duydum... Kalbim parçalandı, %name%. Uğruna savaştığım her şey kül oluyor!', 'I heard you put the five villages to the torch... It broke my heart, %name%. Everything I fought for is turning to ash!'),
        ("Seni durdurup yere sermem gerekirdi. Ama Dan'ı da Nawaki'yi de kaybettikten sonra bir de seni toprağa veremem.", "I should strike you down right here. Yet after losing Dan and Nawaki, I can't bear burying you too."),
        ('Yanında kalacağım, lanet olsun... Ama ellerini o ateşten çekene kadar gölgen gibi ensende olacağım!', "Damn it, I'll stay beside you... But I'll be right at your shoulder until I pull you out of that fire!"),
    ],
    'dark_reject': [
        ("Köyler yanarken senin arkana saklanacağımı mı sandın, %name%? Ben Konoha'nın Beşinci Hokage'siyim!", "Did you think I'd look away while villages burn, %name%? I am the Fifth Hokage of Konoha!"),
        ('Sana gönlümü verdim ama halkımın kanını satacak değilim. Bir daha bana o isimle seslenme!', "I gave you my heart, not my people's lives to trade away. Don't ever call me by that name again!"),
        ('Arkanı dön ve git, yoksa bir sonraki adımda bu yumruk seni bir daha kalkamayacağın yere gömer!', "Turn around and walk away, or my next punch puts you somewhere you'll never get back up from!"),
    ],
    'dark_c_kill': ('Hemen şimdi kılıcını çekip onu indir', 'Draw your blade and strike her down now'),
    'dark_c_leave': ('Silahını indir ve gitmesine izin ver', 'Lower your weapon and let her go'),
    'dark_kill': [
        ("Gözünü kırpmadan ileri atılıyorsun; çeliğin soğuk ucu Tsunade'nin karnını delip geçiyor.", "Without blinking, you lunge forward; the cold steel drives straight through Tsunade's stomach."),
        ('Güçlü omuzları bir anda çöküyor, Tsunade ağır adımlarla dizlerinin üstüne düşüyor.', 'Her proud shoulders give way at once, and Tsunade sinks heavily onto her knees.'),
    ],
    'dark_kill_last': ('Yine... kaybettim... Keşke o bahsi hiç... oynamasaydım, %name%...', "Lost... again... I wish I'd never... placed that bet, %name%..."),
    'dark_leave': [
        ('Bir dahaki karşılaşmamızda merhamet bekleme, %name%. Köylerin hesabını bizzat ben soracağım.', "Expect no mercy next time we meet, %name%. I'll settle the villages' debt with my own hands."),
        ('Tsunade pelerinini savurup arkasını dönüyor ve gece karanlığında ağaçların arasında kayboluyor.', 'Tsunade whips her cloak around, turns her back, and vanishes among the trees into the night.'),
    ],
    'gift_love': ('Vay, tam da ağzıma layık bir hediye! Şu tat meyhanedeki ucuz mezelerin hepsine bedel, teşekkürler!', "Whoa, now that's a treat worth savoring! That sweetness beats every cheap tavern snack—thank you!"),
    'gift_like': ('Bunu benim için mi getirdin? Düşünceliliğin hoşuma gitti, sağ ol.', "You brought this for me? That's genuinely thoughtful of you—thanks."),
    'gift_neutral': ('Teşekkürler, iş görür. En azından elin boş gelmemişsin.', "Thanks, that works. At least you didn't show up empty-handed."),
    'gift_dislike': ("Bununla şaka mı yapıyorsun? Bir Hokage'ye böyle çer çöp uzatılmaz, kaldır şunu gözümün önünden!", "Is this some kind of joke? You don't hand junk like this to a Hokage—get it out of my sight!"),
    'gift_bouquet': ('Sekiz ayrı çiçek ha... Birinin bana böyle özenle buket toplayacağı aklıma gelmezdi. Çok güzel, %name%.', "Eight different flowers, huh... Never thought someone would gather a bouquet this carefully for me. It's lovely, %name%."),
    'gift_wait': ('Hey, bugünlük hediyeni aldım zaten. Şımartma beni, yarını da düşün!', "Hey, I already got my gift for today. Don't spoil me—save something for tomorrow!"),
    'follow': ('İyi fikir, masa başında oturmaktan paslandım zaten. Önden yürü, %name%!', 'Good call—I was getting rusty sitting behind a desk anyway. Lead the way, %name%!'),
    'stay': ('Tamam, burada bekleyip etrafı kolluyorum. İşin bitince fazla oyalanma ama.', "Alright, I'll hold position and keep watch here. Just don't take all day getting back."),
    'hurt': ('Sen ne yaptığını sanıyorsun?! Bir daha elini kaldırırsan kemiklerini sayarım!', "What the hell do you think you're doing?! Raise a hand to me again and I'll shatter every bone you have!"),
    'q1_ask': [
        ('Eyvah. Üçü de buraya geldi. Eski kumar borçlarımı istiyorlar. Sakın şu Efsanevi Enayi lafını ağzına alma, %name%.', 'Oh, hell. All three are here for my old gambling debts. If you hear the words Legendary Sucker, keep them to yourself, %name%.'),
        ('Hey! Ellerini üstümden çek! %name%, şu üçünü yere serelim. Öndekini bana bırak.', 'Hey! Get your hands off me! %name%, help me take these three down. The one in front is mine.'),
    ],
    'q1_done': [
        ('Hah! Yıllar sonra beni bulmayı becermişler ama yumruğumu unutmuşlar.', 'Hah! They remembered how to find me after all these years. Guess they forgot how hard I hit.'),
        ('Borcu ben öderim. Şey... Beni o hâlde görüp de gülmedin ya, sağ ol, %name%.', "I'll pay what I owe. And, uh... thanks for keeping a straight face back there, %name%."),
        ('Ver bakayım elini. O yumruğu benim için attıysan, şu sıyrığı sarmak da bana düşer.', "Let me see your hand. If you're going to throw a punch for me, the least I can do is wrap those knuckles."),
    ],
    'q2_ask': [
        ('Shizune yine şişelerimi saklamış. Hmph. Ben de kendi meyveli sakemi mayalarım. Bana 12 tatlı meyve getirir misin, %name%?', "Shizune hid my bottles again. Hmph. I'll brew my own berry sake. Bring me 12 sweet berries, will you, %name%?"),
        ('Ham olanları toplama sakın. Geçen sefer bir yudum aldım, iki gün yüzüm ekşidi.', 'Leave the unripe ones. One sip of my last batch and my face stayed puckered for two days.'),
    ],
    'q2_done': [
        ('Hah, tam on iki tane. Birini ez de tadına bakayım... İşte bu! Ver kavanozu, şu meyveleri mayaya yatıralım.', "Hah, twelve on the dot. Crush one for me so I can taste it... That's the stuff! Pass me the jar. Let's get these fermenting."),
        ("İlk kadeh senin. İkincisini Shizune'ye ayırırım. Şişeyi saklamadan önce bir tadına baksın bari.", "First cup's yours. I'll save the second for Shizune. She can at least have a taste before she hides the bottle."),
    ],
    'q3_ask': [
        ("Bu gece Anıt Taşı'nın yanında buluşalım, %name%. Seninle baş başa konuşmak istiyorum.", 'Meet me at the Memorial Stone tonight, %name%. I want a word with you in private.'),
        ('Senin geçmişini hatırlamak için neler verdiğini görüyorum. Ben de kendiminkini anlatmayı hep erteledim. Bu gece anlatacağım.', "I see how hard you try to remember your past. I've been putting off telling you about mine. I'll tell you tonight."),
    ],
    'q3_done': [
        ("Dedemin kolyesini önce kardeşim Nawaki'ye, sonra Dan'a verdim. İkisi de bir gün Hokage olacağını söylerdi.", "I gave my grandfather's necklace to my little brother Nawaki, then to Dan. They both used to say they'd be Hokage someday."),
        ('İkisini de kaybedince bir daha kimseyi sevmemeye yemin ettim. Aynı acıyı bir daha yaşamaktan ödüm kopuyordu.', "After I lost them both, I swore I'd never fall in love again. I was terrified I'd have to go through that pain all over again."),
        ('Ne zaman bahis kazansam başıma bir bela gelir. Şimdi yanımda sen varsın diye kendimi şanslı hissediyorum. Biraz daha kal, olur mu?', 'Every time I win a bet, trouble follows. Sitting here with you, I feel lucky. Stay a little longer, will you?'),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Eski Hesap', 'An Old Debt'),
    'j1_story': ("Üç alacaklı, eski kumar borçlarının peşine düşüp Tsunade'yi buldu. Efsanevi Enayi lakabını duyunca Tsunade'nin yüzü kızardı.", 'Three debt collectors tracked Tsunade down over her old gambling debts. She flushed when they called her the Legendary Sucker.'),
    'j1_goal': ('Üç alacaklıyı da yen.', 'Defeat all three debt collectors.'),
    'j2_title': ('İlk Kadeh', 'The First Cup'),
    'j2_story': ('Shizune şişeleri saklayınca Tsunade kendi meyveli sakesini mayalamaya karar verdi. İlk kadehi %name% için ayıracak.', "After Shizune hid her bottles, Tsunade decided to brew her own berry sake. She's saving the first cup for %name%."),
    'j2_goal': ("Tsunade'ye 12 tatlı meyve getir.", 'Bring Tsunade 12 sweet berries.'),
    'j3_title': ('Biraz Daha Kal', 'Stay a Little Longer'),
    'j3_story': ("Tsunade, %name% ile gece Anıt Taşı'nın yanında buluşmak istedi. Yıllardır içine attığı bir şeyi anlatmaya hazır.", "Tsunade asked to meet %name% at the Memorial Stone at night. She's ready to talk about something she's kept to herself for years."),
    'j3_goal': ('Gece olunca Tsunade ile konuş.', 'Once night falls, talk to Tsunade.'),
}
NEW = {
    'jealous': [
        ('Başka bir kadına kur yaptığını duydum, %name%. Doğru mu?', 'I heard you were flirting with another woman, %name%. Is it true?'),
        ('Bunu bir de başkasından duymak var ya... İşte o fena koydu.', 'And having to hear it from someone else... That really hurt.'),
        ('Hadi, gözümün içine bak da söyle. Bizim aramızdaki şey senin için ne demek?', 'Come on, look me in the eye and tell me. What does what we have mean to you?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Tsunade. Seni kırdım ve bunu telafi etmek istiyorum.', "I'm sorry, Tsunade. I hurt you, and I want to make it up to you."),
    'jealous_c_end': ('Burada bitirelim, Tsunade. Ayrılmak istiyorum.', "Let's end it here, Tsunade. I want to break up."),
    'forgive': [
        ('Peki, %name%. Özrünü kabul ediyorum.', 'All right, %name%. I accept your apology.'),
        ('Yarın yine gel. Bu sözleri içten söylediğini bana göster, olur mu?', 'Come back tomorrow. Show me you meant what you said, will you?'),
    ],
    'leave': [
        ('Keşke özrün içimi rahatlatmaya yetseydi, %name%. Sana eskisi gibi güvenemiyorum.', "I wish your apology were enough to put my mind at ease, %name%. I can't trust you the way I used to."),
        ('Bizim işimiz burada bitti. Hadi git, ben biraz yalnız kalayım.', "It's over between us. Go on, I need some time alone."),
    ],
    'repair_done': [
        ('Hah, geldin demek. Sözünü tutman benim için çok şey ifade ediyor, %name%.', 'Hah, so you came. It means a lot to me that you kept your word, %name%.'),
        ('Gel, yanıma otur, sevgilim. Barıştık, tamam mı?', "Come sit with me, sweetheart. We're good again, all right?"),
    ],
    'breakup_you': ('Tsunade, ayrılmak istiyorum. Bunu yüzüne söylemem gerekiyordu.', 'Tsunade, I want to break up. I owed it to you to say it to your face.'),
    'breakup': [
        ('Öyle mi, %name%? Hah... Bir an kal diyecektim.', 'Is that so, %name%? Hah... For a second I almost asked you to stay.'),
        ('Peki, kararın buysa git. Kadehimi alıp biraz hava alacağım.', "All right, if that's your decision, go. I'm taking my cup outside for some air."),
    ],
    'rival': [
        ('Sevgilin varmış, %name%. Bana kur yaparken bunu da söyleseydin ya.', "So you have a girlfriend, %name%. You could've mentioned that while you were flirting with me."),
        ('Hm... Bir an söylediklerine inandım. Neyse, bu iş burada kalsın.', "Hm... For a moment I believed what you were saying. Well, let's leave it here."),
    ],
    'open_you': ('Tsunade, açık bir ilişkiye ne dersin? Birlikte kalıp başkalarıyla da görüşebilir miyiz?', 'Tsunade, how would you feel about an open relationship? Could we stay together and see other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Sevdiğim adamla ikimize ait bir hayat istiyorum.', "No, %name%. I want a life that's just for me and the man I love."),
        ('Benim kararım bu. Sen de ne istediğini iyice düşün, olur mu?', "That's my decision. Take some time to think about what you want too, will you?"),
    ],
    'gossip': ('Hmph, sevgilinin arkasından başkasına kur yaptığını duydum, %name%. Senden daha iyisini beklerdim.', "Hmph, I heard you were flirting with someone behind your girlfriend's back, %name%. I expected better from you."),
    'after': [
        ('Otur, %name%. Döndüğünden beri gözlerin bomboş bakıyor, neyin var senin?', "Sit down, %name%. You've had that empty look in your eyes since you got back. What's wrong?"),
        ('Hadi, gözümün içine bak da söyle. Hâlâ benimle olmak istiyor musun?', 'Come on, look me in the eye and tell me. Do you still want to be with me?'),
    ],
    'after_stay': [
        ('Hah... Ben de seni bırakmak istemiyorum, %name%. Yüreğim ağzıma geldi be.', "Hah... I don't want to let you go either, %name%. Damn, you had my heart in my throat."),
        ('Bir şey sakladığın gözlerinden belli, hayatım. Gel, biraz daha yanımda otur.', "I can see in your eyes that you're hiding something, love. Come sit with me a little longer."),
    ],
}
