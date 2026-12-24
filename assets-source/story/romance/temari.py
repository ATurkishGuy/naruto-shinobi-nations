"""Romance dialogue: temari (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Bir dakika, mühürlü yolcu. Rüzgâr bile senin adımlarını saklayamıyor; burada ne işin var?', "Hold on, sealed traveller. Even the wind can't hide your footsteps—what brings you here?"),
        ("Ben Kum Köyü'nden Temari. Yelpazemi açmadan önce kim olduğunu söylesen iyi olur.", "I'm Temari of the Sand. Better tell me who you are before I open my fan."),
        ('Yüzünde eski savaşların izi var ama köy arması yok. İlginç bir adamsın.', "You've got old wars written on your face, yet no village crest. Interesting."),
    ],
    'meet_c_warm': ('Adım %name%. Geçmişimi pek hatırlamasam da dostça geldim.', "I'm %name%. I don't remember much of my past, but I come in peace."),
    'meet_c_play': ('Adım %name%. O dev yelpazeyle karşılanmak da ayrı bir şansmış.', "I'm %name%. Being greeted with a fan that big is quite the welcome."),
    'meet_c_cold': ('Adım %name%. Yoluma çıkmazsan işim çabuk biter.', "I'm %name%. Stay out of my way and I'll be quick."),
    'meet_r_warm': ('Hafızan gitmiş olabilir ama gözlerin yalan söylemiyor, %name%. Şimdilik gözüm üstünde.', "Your memory may be gone, %name%, but your eyes don't lie. I'll keep an eye on you for now."),
    'meet_r_play': ('Hah, cesursun bari! Çenen kadar bileğin de sağlamsa anlaşırız, %name%.', "Ha, bold at least! If your sword arm matches your mouth, we'll get along, %name%."),
    'meet_r_cold': ('Sert çıktın. Bir dahaki sefere o soğukluğu çöl fırtınasında söndürürüm, bilmiş ol.', "Tough talk. Next time I'll blow that cold act away in a sandstorm, count on it."),
    'greet_met': ('Selam, %name%. Rüzgâr seni yine buralara mı attı, yoksa özledin mi?', 'Hey, %name%. Did the wind blow you back here, or did you miss me?'),
    'greet_dating': ('Geldin demek. Sen yokken buralar fazla sessizdi, itiraf edeyim.', "So you're here. I'll admit, it got a bit too quiet without you around."),
    'greet_married': ('Hoş geldin, %name%. Bugün yorgun görünüyorsun; önce biraz nefes al, sonra konuşuruz.', "Welcome back, %name%. You look worn out today—catch your breath first, then we'll talk."),
    'greet_cold': ('Yine mi sen? İşin yoksa gölge etme, rüzgârımı kesiyorsun.', "You again? If you've got nothing to say, step aside—you're blocking my breeze."),
    'chat_a': [
        ('Gaara artık Kazekage, Kankurō da kukla işlerinden başını kaldırmıyor. Bazen onları hâlâ kollayasım geliyor.', "Gaara's the Kazekage now, and Kankurō's buried in his puppets. Sometimes I still catch myself looking out for them."),
        ('Alışkanlık işte; ablalık kolay kolay bitmiyor. Ama artık sırtımı yaslayabileceğim birileri var.', "Old habits die hard—being the older sister never really ends. Still, it's nice having someone I can lean on."),
    ],
    'chat_b': [
        ("Kum Köyü'nün diplomatik evrakları beni savaştan daha çok yoruyor desem inanır mısın?", "Would you believe me if I said Sand's diplomatic paperwork wears me out more than battle?"),
        ('Arada sırada fırından yeni çıkmış sıcak bir tatlı patates olmasa o masada sabaha kadar uyuyakalırım.', "If it weren't for a hot roasted sweet potato now and then, I'd fall asleep right at that desk."),
    ],
    'chat_c': [
        ('Savaş bittikten sonra bile rüzgârın yönünü dinlemekten vazgeçemedim. Eski alışkanlıklar kolay silinmiyor.', "Even after the war ended, I couldn't stop listening to the wind. Old habits don't fade easily."),
        ('Senin de omuzlarında ağır bir geçmiş var, farkındayım. Anlatmak istersen dinlerim.', "I can tell you carry a heavy past on your shoulders too. Whenever you want to talk, I'm listening."),
    ],
    'flirt_a': [
        ('Böyle tatlı dille her kapıyı açabileceğini mi sanıyorsun? İtiraf edeyim, biraz işe yarıyor.', "Think sweet talk like that opens every door? I'll admit, it's working a little."),
        ('Ama fazla şımarma. Bir bakışla seni iki adım geriye savurabilirim, biliyorsun değil mi?', "Don't get cocky, though. You know I could blow you two steps back with one swing, right?"),
    ],
    'flirt_b': [
        ('Yüzümün kızardığını falan sanıyorsan yanılıyorsun, çöl güneşi vurdu sadece!', "If you think I'm blushing, you're wrong—it's just the desert sun!"),
        ('...Gerçi bunu sadece senin söylemene izin veririm. Bir daha söyle bakalım.', "...Still, you're the only one I'd let say that. Go on, say it again."),
    ],
    'confess_you': ('Temari, yanında durduğum her an daha güçlü hissediyorum. Benimle olur musun?', 'Temari, I feel stronger every moment I stand beside you. Will you be mine?'),
    'confess': [
        ('Vay be... Senin gibi sessiz bir adamdan böyle net bir söz duymayı beklemiyordum.', "Well now... I didn't expect a quiet guy like you to speak up so plainly."),
        ('Lafı dolandırmadın, hoşuma gitti. Zaten uzun zamandır başkasını yanıma yakıştıramıyordum.', "You didn't beat around the bush, I like that. Honestly, I haven't pictured anyone else beside me for a while."),
        ('Tamam, %name%. Ama baştan söyleyeyim: benimle yürümek kolay değildir, ayak uyduracaksın.', "Alright, %name%. Just so you know up front—walking with me isn't easy, so you'd better keep up."),
    ],
    'propose_you': ('Hayatımın geri kalanını seninle geçirmek istiyorum, Temari. Benimle evlenir misin?', 'I want to spend the rest of my life with you, Temari. Will you marry me?'),
    'propose': [
        ('Bekle... Bu ciddi, değil mi? Şu an elim ayağım dolandı, bunu bana nasıl yaparsın!', "Wait... You're serious, aren't you? You actually got me flustered—how dare you!"),
        ('Kankurō duyunca kesin dilime düşecek, Gaara da sessizce gülümseyecektir. Ama umurumda değil.', "Kankurō's never going to let me hear the end of it, and Gaara will give that quiet smile. I don't care."),
        ('Evet, %name%. Seninle bir yuva kurmaya varım. Elimi bir daha bırakma.', "Yes, %name%. I'll build a home with you. Don't let go of my hand."),
    ],
    'wedding': [
        ("Kum Köyü'nün yüksek terasında ılık akşam rüzgârı esiyor; birkaç fener ve yalnızca en yakınlarınız orada.", "A warm evening breeze sweeps across Sunagakure's high terrace; a few lanterns glow, with only your closest kin gathered."),
        ('Temari o sert zırhını çıkarmış, yüzünde sakin bir gururla senin tam karşında duruyor.', 'Temari has set aside her battle gear, standing before you with quiet pride in her eyes.'),
        ('Ne kadar sert fırtına çıkarsa çıksın sırtını kollayacağım, %name%. Artık senin rüzgârın benim.', "No matter how fierce the storm gets, I'll guard your back, %name%. From today, my wind is yours."),
    ],
    'dark_stay': [
        ('Köylerin yandığını duydum, %name%. Bu nasıl bir yol böyle? Midem bulanıyor, elim yelpazeye gidiyor!', 'I heard the villages are burning, %name%. What kind of path is this? It makes me sick, and my hand is on my fan!'),
        ('Ama... sana bu kadar bağlanmışken sana yelpazemi kaldıramıyorum. Aklımı kaçırmış olmalıyım.', "Yet... after caring for you this much, I can't raise my fan against you. I must be losing my mind."),
        ("Yanında kalacağım. Ama tek bir şartım var: Gaara ve Kankurō'ya dokunursan seni kendi ellerimle durdururum!", "I'll stay by your side. On one condition: lay a finger on Gaara or Kankurō, and I'll stop you myself!"),
    ],
    'dark_reject': [
        ('Beş köye savaş açtığını, masumların evlerini yaktığını öğrendim. Bunu senden hiç beklemezdim!', 'I learned you declared war on the five villages and burned innocent homes. I never expected this from you!'),
        ('Sana saygı duymuştum, hatta kalbimi açmıştım. Meğer gölgenin içinde bambaşka bir canavar saklıymış.', 'I respected you—I even opened my heart to you. Turns out a monster was hiding behind that face.'),
        ('Yolumuz buraya kadarmış! Bir daha karşıma çıkarsan bu yelpaze seni toza çevirecek!', 'This is where our road ends! Cross my path again, and this fan will blow you to dust!'),
    ],
    'dark_c_kill': ('Konuşmasına fırsat verme, kılıcını çek.', "Don't let her speak—draw your blade."),
    'dark_c_leave': ('Elini indir, gitmesine izin ver.', 'Lower your hand and let her go.'),
    'dark_kill': [
        ("Göz açıp kapayana dek ileri atılıyorsun; soğuk çelik Temari'nin karnını yarıp geçiyor.", "Before she can blink, you lunge forward; cold steel pierces straight through Temari's stomach."),
        ('Yelpazesi elinden kayıp yere düşüyor, nefesi kesilen Temari dizlerinin üstüne çöküyor.', 'Her fan slips from her grip to the ground, and Temari collapses onto her knees, breathless.'),
    ],
    'dark_kill_last': ('Kankurō... Gaara... benden sonra... sakın durmayın...', "Kankurō... Gaara... after I'm gone... don't ever stop..."),
    'dark_leave': [
        ('Buna pişman olacaksın. Bir dahaki karşılaşmamızda acımayacağım!', "You'll regret letting me walk away. Next time we meet, I won't hold back!"),
        ('Temari arkasını dönüp fırtına gibi uzaklaşıyor; rüzgâr ardında yalnızca toz bırakıyor.', 'Temari turns and strides away like a storm, leaving only swirling dust behind.'),
    ],
    'gift_love': ('Dur bir saniye, bunu benim için mi getirdin? En sevdiğim şey olduğunu nereden bildin, çok mutlu oldum!', "Wait a second, you brought this for me? How'd you know it's my favorite—I love it!"),
    'gift_like': ('Güzel düşünmüşsün, hoşuma gitti. Boşuna ince ruhlu dememişim sana.', "Thoughtful of you—I like it. Guess I wasn't wrong about you having a gentle side."),
    'gift_neutral': ('Sağ ol, iş görür. Düşünmen yeterli.', "Thanks, this works. It's the thought that counts."),
    'gift_dislike': ('Şaka mı yapıyorsun? Bunu bana değil, çöl akbabalarına ver!', 'Are you joking? Give that to the desert vultures, not me!'),
    'gift_bouquet': ('Sekiz ayrı çiçek mi? Rüzgârın bile taşıyamayacağı kadar özenmişsin... Teşekkür ederim, %name%.', 'Eight different flowers? You put more care into this than the wind could carry... Thank you, %name%.'),
    'gift_wait': ('Bugün zaten bir şey verdin ya, acele etme. Yarın yine gelirsin.', "You already gave me something today—don't rush. Come back tomorrow."),
    'follow': ('Tamam, önden yürü. Sırtını kollamak benim işim.', 'Alright, lead the way. Watching your back is my job.'),
    'stay': ('Peki, şimdilik burada bekliyorum. Çok oyalanma da dön.', "Fine, I'll wait here for now. Just don't take too long coming back."),
    'hurt': ('Ne yaptığını sanıyorsun?! Bana el kaldırmanın bedelini ağır ödersin!', "What do you think you're doing?! You'll pay dearly for raising a hand to me!"),
    'q1_ask': [
        ('Dört kaçak ninja kervana saldırıyor! %name%, arabayı kolla.', 'Four rogue ninja are attacking the caravan! %name%, cover the wagon.'),
        ("Yelpazemi açınca Rüzgâr Orağı'yla önlerini keseceğim. Bakalım işaretimi bekleyebilecek misin.", "I'll open my fan and cut them off with my Wind Scythe. Let's see if you can wait for my signal."),
    ],
    'q1_done': [
        ('Dördü de yerde. Arabacı sonunda dizginleri gevşetti. İyi iş, %name%.', 'All four are down. The driver finally eased his grip on the reins. Nice work, %name%.'),
        ("Shikamaru'yu bile kaç kez mat ettim. Sıkışınca sen nasıl bir hamle yaparsın diye merak ettim.", "I've checkmated Shikamaru more times than I can count. I wanted to see what move you'd make under pressure."),
        ('Bir dahaki sefere planı beraber kurarız. Aklında olsun, herkese söylemem bunu.', "Next time we'll make the plan together. I don't say that to just anyone."),
    ],
    'q2_ask': [
        ('Kervanı kurtardık ama son savuruşta yelpazemin dengesi bozuldu. Bana 4 Rüzgar Otu getir.', 'We saved the caravan, but that last swing threw my fan off balance. Bring me 4 sprigs of Wind Grass.'),
        ('Sapını yeniden saracağım. Şu hâliyle üçüncü ayı açarsam yelpaze elimde döner.', "I'll rewrap the handle. If I open it to the third moon like this, the fan'll twist in my grip."),
    ],
    'q2_done': [
        ('Dördü de sağlam. Sonuncusunu da şu gevşek yere sıkıştırdım mı... Hah! Şimdi avucuma tam oturdu.', 'All four intact. Tuck the last one into this loose spot and... ha! Fits my hand again.'),
        ('İlk denememde yanımda dur, %name%. Üçüncü ayı açtığımda yanımda pek kimseyi istemem. Sen kal.', 'Stand beside me for the first swing, %name%. I rarely let anyone this close when I open the third moon. You can stay.'),
    ],
    'q3_ask': [
        ("%name%, Suna'nın çölüne gidiyoruz. Önden yürü, ben peşindeyim. Kuma varınca dur da konuşalım.", "%name%, we're going to the desert around Suna. Lead the way. I'll follow. Stop when we reach the sand so we can talk."),
        ('Gaara Kazekage oldu diye öğün atlamayı bırakmadı. Kankurō da kuklasına dalınca kendini unutuyor. Özledim şu ikisini.', "Being Kazekage never stopped Gaara from skipping meals. Kankurō forgets to eat when he's working on a puppet. I miss those two."),
    ],
    'q3_done': [
        ('İşte bu rüzgârı özlemişim. Kankurō küçükken ağzı kumla dolana kadar konuşurdu. Gaara hâlâ ona gülerken yüzünü çeviriyor.', 'I missed this wind. As a kid, Kankurō would talk till his mouth filled with sand. Gaara still turns away when he laughs at him.'),
        ('Al, bir yudum su iç. Bana bak, matarayı geri vermeden önce bir yudum daha al.', 'Here, drink some water. And look at me. Take another sip before you hand that back.'),
        ('İyi ki geldin, %name%. Biraz daha kal. Şu rüzgârı beraber dinleyelim.', "I'm glad you came, %name%. Stay a little longer. Let's listen to the wind."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Kervan Yolunda', 'On the Caravan Road'),
    'j1_story': ('Dört kaçak ninja kervana saldırıyor. Temari, yolcuları korurken %name% baskı altında nasıl davranacak, görmek istiyor.', 'Four rogue ninja attack a caravan. As Temari protects the travelers, she wants to see how %name% handles the pressure.'),
    'j1_goal': ('Kervana saldıran 4 kaçak ninjayı yen.', 'Defeat the 4 rogue ninja attacking the caravan.'),
    'j2_title': ('Üçüncü Ay', 'The Third Moon'),
    'j2_story': ("Kervan çatışmasından sonra Temari'nin dev yelpazesi elinde dönmeye başlıyor. Temari, sapını Rüzgar Otu ile yeniden sarmak istiyor.", "After the caravan fight, Temari's giant fan twists in her grip. She plans to rewrap its handle with Wind Grass."),
    'j2_goal': ("Temari'ye 4 Rüzgar Otu getir.", 'Bring Temari 4 sprigs of Wind Grass.'),
    'j3_title': ('Eve Dönen Rüzgâr', 'The Wind Back Home'),
    'j3_story': ("Temari kardeşlerini özlüyor ve %name% ile Suna'nın çölüne gitmek istiyor.", 'Temari misses her younger brothers and asks %name% to go with her to the desert around Suna.'),
    'j3_goal': ("Temari'yle bir çöle git ve orada onunla konuş.", 'Take Temari to a desert and talk to her there.'),
}
NEW = {
    'jealous': [
        ('Seni o kadınla gördüm, %name%. Bana nasıl bakıyorsan ona da öyle bakıyordun.', 'I saw you with that woman, %name%. You looked at her the way you look at me.'),
        ('Şakaydı falan deme. Flört ettiğini anlayacak kadar iyi tanıyorum seni.', "Don't tell me it was a joke. I know you well enough to tell when you're flirting."),
        ('Sana sırtımı yaslayabileceğimi sanmıştım. Söyle bakalım, şimdi sana nasıl güveneyim?', 'I thought I could lean on you. Tell me, how am I supposed to trust you now?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Temari. Seni kırdım, telafi etmek istiyorum.', "I'm sorry, Temari. I hurt you, and I want to make it up to you."),
    'jealous_c_end': ('Haklısın, Temari. Bence burada bitirelim.', "You're right, Temari. I think we should end it here."),
    'forgive': [
        ('Peki, %name%. Seni affediyorum ama hâlâ canım yanıyor.', 'Alright, %name%. I forgive you, but it still hurts.'),
        ('Yarın yanıma gel. Özründe ciddiysen bunu bana gösterirsin.', 'Come see me tomorrow. If you meant that apology, you can show me.'),
    ],
    'leave': [
        ('Özrünü duydum, %name%. Ama bu kırgınlığı içime atıp seninle devam edemem.', "I heard your apology, %name%. But I can't bury how much this hurts and stay with you."),
        ('Bizim yolumuz buraya kadarmış. Hoşça kal.', 'I guess this is where our road ends. Goodbye.'),
    ],
    'repair_done': [
        ('Geldin demek. Sözünü tutman iyi geldi, itiraf edeyim.', "So you came. I'll admit, it felt good to see you keep your word."),
        ('Tamam, %name%. Gel, yanımda yürü.', 'Alright, %name%. Come walk beside me.'),
    ],
    'breakup_you': ('Temari, düşündüm de... Ayrılmak istiyorum.', "Temari, I've thought about it... I want to break up."),
    'breakup': [
        ('Öyle mi... Bir an şaka yapıyorsun sandım.', 'Is that so... For a moment I thought you were joking.'),
        ('Peki, %name%. Bırak da bu kez ben önden gideyim.', 'Alright, %name%. Let me go ahead this time.'),
    ],
    'rival': [
        ('Sevgilin varmış, %name%. Bunu bana o tatlı lafları etmeden önce söyleyebilirdin.', "So you have a girlfriend, %name%. You could've told me before all that sweet talk."),
        ('İtiraf edeyim, az kalsın sana inanıyordum. Şimdi aramızda biraz mesafe olsun.', "I'll admit, I almost believed you. Let's keep some distance now."),
    ],
    'open_you': ('Temari, birlikte kalıp başka insanlarla da görüşsek olur mu?', 'Temari, could we stay together and see other people too?'),
    'open_refuse': [
        ('Olmaz, %name%. Birlikteysek birbirimize sadık kalırız.', "No, %name%. If we're together, we stay faithful to each other."),
        ('Sen başka türlü istiyorsan karar senin. Ben açık ilişkiye varım diyemem.', "If you want something different, that's your choice. I can't say yes to an open relationship."),
    ],
    'gossip': ('Kulağıma geldi, %name%. Sevgilinin arkasından başkasına tatlı dil dökmek de sana hiç yakışmadı.', "Word got around, %name%. I expected better of you than to sweet-talk someone else behind your girlfriend's back."),
    'after': [
        ('Döndüğünden beri yüzüme doğru dürüst bakmadın, %name%. Ne oldu sana?', "You haven't really looked at me since you got back, %name%. What happened to you?"),
        ('Lafı dolandırmayacağım. Hâlâ benimle olmak istiyor musun?', "I'm not going to beat around the bush. Do you still want to be with me?"),
    ],
    'after_stay': [
        ('Peki, %name%. Ben de seni yanımda istiyorum, bunu bil.', 'All right, %name%. I want you by my side too, just so you know.'),
        ('Bir şey saklıyorsun, onu da görüyorum. Gel, rüzgâr kesilene kadar omzuma yaslan.', "I can see you're hiding something too. Come lean on my shoulder until the wind dies down."),
    ],
}
