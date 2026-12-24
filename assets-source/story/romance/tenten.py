"""Romance dialogue: tenten (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Hey! Buraya yeni gelen yabancı sensin, değil mi? Duruşundan eski bir savaşçı olduğun belli.', "Hey! You're the newcomer around here, aren't you? Anyone can tell from your stance you're a seasoned fighter."),
        ("Ben Tenten, Konoha'nın silah ustasıyım. Parşömenimden tek seferde yüzlerce bıçak çıkarırım!", "I'm Tenten, Konoha's weapons specialist. I can summon hundreds of blades from a single scroll!"),
        ('Belindeki kının dengesi fena değil ama biraz bakım istiyor gibi. Yardım lazımsa buradayım!', "The balance on your scabbard isn't bad, though it looks like it needs care. I'm here if you need a hand!"),
    ],
    'meet_c_warm': ('Tanıştığımıza sevindim, Tenten. Gözün gerçekten keskinmiş.', 'Nice to meet you, Tenten. You really have a sharp eye.'),
    'meet_c_play': ('Bıçaklara bu kadar özen gösteren birini yakından tanımak isterim.', "I'd love to get to know someone who cares this much about her blades."),
    'meet_c_cold': ('Silahlarıma ben bakarım. İşine bak.', 'I take care of my own weapons. Mind your business.'),
    'meet_r_warm': ('Teşekkürler! İyi bir çeliği de iyi bir niyeti de uzaktan tanırım. Yine uğra, olur mu?', 'Thanks! I know good steel and good intentions when I see them. Drop by again, okay?'),
    'meet_r_play': ('Haha, lafı hiç dolandırmıyorsun! Bakalım bileğin de dilin kadar hızlı mıymış.', "Haha, you don't beat around the bush! Let's see if your wrist is as quick as your tongue."),
    'meet_r_cold': ('Amma sertsin ha... Peki, nasıl istersen. Çeliğin körelirse yerimi biliyorsun.', 'Whew, cold as steel... Alright, suit yourself. You know where to find me if your edge dulls.'),
    'greet_met': ('Selam %name%! Tam da parşömenlerimi düzenliyordum, iyi ki geldin.', 'Hey %name%! I was just sorting out my scrolls, glad you stopped by.'),
    'greet_dating': ('%name%! Seni görünce günüm bir anda aydınlanıyor. Yine ne macera peşindesin?', '%name%! My whole day brightens up the second I see you. What trouble are you up to now?'),
    'greet_married': ('Hoş geldin hayatım. Çayı koydum, bileğin sızlıyorsa bugün silahları ben taşırım!', "Welcome home, love. The tea is on, and if your arm aches, I'll carry the gear today!"),
    'greet_cold': ('İşin yoksa dükkânın önünü kapatma, %name%. Şu an seninle konuşacak havamda değilim.', "If you don't need anything, don't block the shop, %name%. I'm not in the mood to talk."),
    'chat_a': [
        ('Savaştan sonra herkes silahları bıraktı sanıyor ama iyi bir kunai her zaman zanaat ister.', 'People think everyone put weapons away after the war, but a good kunai still takes craft.'),
        ('Dükkân bazen sessiz oluyor, yine de her parşömeni yağlayıp dizmek bana huzur veriyor.', 'The shop gets quiet sometimes, yet oiling and lining up every scroll still brings me peace.'),
    ],
    'chat_b': [
        ('Eskiden Lee ve Guy Sensei yüzünden günüm hep koşuyla geçerdi; şimdi o enerjiyi özlüyorum.', 'Back then Lee and Guy Sensei had me running all day; honestly, I miss that ridiculous energy.'),
        ('Bazen antrenman sahasına çıkıp tek başıma hedef vuruyorum, eskisi gibi tam isabet!', 'Sometimes I head out to the training grounds and throw at targets alone—still bullseye every time!'),
    ],
    'chat_c': [
        ('Gençken daha iyi bir silah ustası olmak için demir dövmeyi bile öğrenmeye kalkmıştım.', 'When I was younger, I even tried learning smithing just to become a better weapons master.'),
        ('Şimdi ağır çekiç yerine sağlam bir fincan çay ve keskin birkaç shuriken yetiyor bana.', 'Nowadays, a sturdy cup of tea and a few sharp shuriken are more than enough for me.'),
    ],
    'flirt_a': [
        ('D-dur bir dakika! Ben burada silahları konuşuyoruz sanıyordum, sen konuyu nereye getirdin!', 'H-hey, hold on! Here I thought we were talking weapons, and you pull a line like that!'),
        ('Yüzüm kızardıysa sıcak ocağın yanından yeni kalktığım içindir, başka bir şey sanma sakın!', "If my face is red, it's just from standing by the forge—don't go getting the wrong idea!"),
    ],
    'flirt_b': [
        ('Gülümsememle kalbini mi çaldım? Haha, hedefi tam on ikiden vuran benim sanırdım!', 'Stole your heart with a smile? Haha, and here I thought I was the one who never missed!'),
        ('Ama yalan söylemeyeceğim... Senin yanında gardımı indirmek hiç zor gelmiyor.', "Still, I won't lie... letting my guard down around you comes awfully easy."),
    ],
    'confess_you': ('Tenten, yanında kendimi yeniden buluyorum. Kız arkadaşım olur musun?', "Tenten, I feel like myself again when I'm with you. Will you be my girlfriend?"),
    'confess': [
        ('Cidden mi, %name%? Bir an şaka yapıyorsun sandım ama gözlerin hiç öyle bakmıyor.', 'Seriously, %name%? For a second I thought you were joking, but your eyes say otherwise.'),
        ('Benim gibi sürekli çelik ve barut kokan birinin yanında sıkılmazsın, değil mi? Şaka yapıyorum!', "You won't get bored around someone who always smells of steel and gunpowder, right? Just kidding!"),
        ('Tabii ki olurum! Bundan sonra aynı yolda, sırt sırta yürüyoruz.', 'Of course I will! From now on, we walk the same road, back to back.'),
    ],
    'propose_you': ('Bu yüzük hiçbir silah kadar keskin değil ama kalbim seninle, Tenten. Benimle evlenir misin?', "This ring isn't sharp like any blade, but my heart is yours, Tenten. Will you marry me?"),
    'propose': [
        ('Dur... ellerim titriyor, normalde ağır kılıç taşırken bile böyle olmam!', "Wait... my hands are shaking, and they don't even shake carrying giant broadswords!"),
        ('Geçmişin ne kadar ağır olursa olsun, seninle bir ömür kurmaktan hiç korkmuyorum, %name%.', "No matter how heavy your past is, I'm not afraid to build a whole life with you, %name%."),
        ('Evet! Bin kere evet! Şimdi getir şu yüzüğü, yoksa ağlamaya başlayacağım.', 'Yes! A thousand times yes! Now put that ring on before I actually start crying.'),
    ],
    'wedding': [
        ("Konoha'nın eski antrenman sahasının kenarındaki kiraz ağaçlarının altına küçük bir çardak kuruluyor.", "A small pavilion is set beneath the cherry trees beside Konoha's old training grounds."),
        ('Silah sandıkları çiçeklerle süslenmiş; Tenten sade beyaz elbisesiyle her zamankinden parlak gülümsüyor.', 'Weapon crates stand adorned with blossoms; in a simple white dress, Tenten smiles brighter than ever.'),
        ('Savaşta da barışta da elini bırakmayacağım, %name%. Artık en güvenli sığınağın benim.', 'In war or in peace, I will never let go of your hand, %name%. From today on, I am your safest harbor.'),
    ],
    'dark_stay': [
        ('Beş köye savaş açtığını, köylerin yandığını duydum %name%... Kalbim paramparça.', 'I heard you declared war on the five villages, that villages are burning, %name%... My heart is in pieces.'),
        ('Yüzüne bakınca hâlâ o tanıdığım sıcak adamı görüyorum, nasıl bu kadar karardın bilmiyorum.', "When I look at your face I still see the warm man I knew; I don't know how things grew so dark."),
        ('Senden vazgeçemiyorum. Yanında kalacağım, ama ellerini daha fazla kana bulama diye her gün karşına çıkacağım.', "I can't give you up. I'll stay by your side—only so I can stand before you every day and keep you from staining your hands further."),
    ],
    'dark_reject': [
        ('Köylerin küle döndüğünü öğrendim. Bunca insanın ahı üstüne mi kuracaktık hayatımızı?', 'I found out the villages are turning to ash. Was this the foundation we were going to build our lives on?'),
        ('Gerçeği benden hep sakladın. Seninle yürüdüğüm her adım için kendime kızıyorum.', "You hid the truth from me the whole time. I'm furious with myself for every step I walked beside you."),
        ('Bitti, %name%. Yolumuzu ayırıyoruz; bir daha karşıma çıkarsan parşömenimi seni durdurmak için açarım!', "It's over, %name%. We're parting ways—if you cross my path again, I'll unseal my scroll to stop you!"),
    ],
    'dark_c_kill': ('Şimdi işini bitir', 'Strike her down now'),
    'dark_c_leave': ('Gitmesine izin ver', 'Let her go'),
    'dark_kill': [
        ('Sözünü bitirmesine fırsat vermeden atılıyorsun; kılıcın bir anda karnına saplanıyor.', 'Without giving her a chance to finish, you lunge; your blade pierces straight through her stomach.'),
        ('Tenten dizlerinin üstüne çöküyor, parşömeni elinden kayıp yere düşüyor.', 'Tenten collapses to her knees as her weapon scroll slips from her hand to the ground.'),
    ],
    'dark_kill_last': ('Güvendiğim... el bu muydu...?', 'Was this... the hand I trusted...?'),
    'dark_leave': [
        ('Gözlerindeki o bakışı bir daha görmek istemiyorum. Elveda...', 'I never want to see that look in your eyes again. Goodbye...'),
        ('Tenten arkasını dönüp geceye karışıyor; geride yalnızca rüzgârda savrulan boş bir parşömen kalıyor.', 'Tenten turns away and vanishes into the night; only an empty scroll remains fluttering in the wind.'),
    ],
    'gift_love': ('İşte tam benim tarzım bir hediye! Yeni silahlar ve talimler için bundan iyisi olamazdı, sağ ol!', "Now that's a gift right up my alley! Nothing beats this for new blades and practice—thanks!"),
    'gift_like': ('Benim için mi getirdin? Ne incelik, çok sevindim gerçekten!', 'You brought this for me? How thoughtful—I really love it!'),
    'gift_neutral': ('Teşekkürler, düşüncen yeter. Bir kenara koyayım da kaybolmasın.', "Thanks, it's the thought that counts. Let me put this aside so it doesn't get lost."),
    'gift_dislike': ('Iyy, bunu gerçekten bana mı uzatıyorsun? Geri al şunu lütfen, midem kalktı!', 'Ew, are you seriously handing me that? Take it back, please—my stomach is turning!'),
    'gift_bouquet': ('Sekiz çiçekli buket mi? Silah ustasına çiçek almak aklına nereden geldi... Çok güzeller!', "An eight-flower bouquet? Who thinks to buy flowers for a weapons master... They're gorgeous!"),
    'gift_wait': ('Bugünlük hediyeni zaten aldım ya, şımartma beni! Yarın görüşürüz.', "I already got my gift from you today, don't spoil me! See you tomorrow."),
    'follow': ('Parşömenim hazır, kılıcım keskin! Hadi yola çıkalım, arkanı kollarım.', "My scroll is ready and my blades are sharp! Let's head out—I've got your back."),
    'stay': ('Tamam, burada kalıp çevreyi gözlüyorum. Çok gecikme, olur mu?', "Alright, I'll wait right here and keep watch. Don't stay gone too long, okay?"),
    'hurt': ('Hey! Ne yaptığını sanıyorsun?! Bir daha savurursan elimden çekeceğin var!', "Hey! What do you think you're doing?! Swing at me again and you'll regret it!"),
    'q1_ask': [
        ('Çocukken Tsunade gibi efsane bir kunoichi olmayı düşlerdim. Benim de adımı silah parşömenlerimle duysunlar istiyorum.', 'As a kid, I dreamed of becoming a legendary kunoichi like Tsunade. I want people to know me for my weapon scrolls.'),
        ('Yeni bıçaklar döveceğim. Bana 8 demir külçesi getirir misin?', "I'm forging a new set of blades. Can you bring me 8 iron ingots?"),
    ],
    'q1_done': [
        ('Sekizi de burada! İlk kunainin sapına küçücük bir işaret kazıyacağım. Bunu yapmamda kimin payı var, unutmayayım.', "All eight! I'll carve a little mark into the first kunai's handle so I remember who helped me make it."),
        ('Ocağı yakarken yanımda kalır mısın, %name%? İlk çekiç sesini beraber duyalım.', 'Will you stay while I light the forge, %name%? I want you here for the first strike of the hammer.'),
    ],
    'q2_ask': [
        ('Guy Takımı hep şafakta idmana çıkardı. Lee o saatte bile fazladan bir tur isterdi. Aklım almıyor hâlâ!', "Team Guy always trained at dawn. Lee would ask for an extra lap even at that hour. I still don't get it!"),
        ('Şafakta yanıma gel, %name%. Ben parşömenden silah çıkarıp sana fırlatacağım, sen de sıyrılacaksın. Var mısın?', "Meet me at dawn, %name%. I'll pull weapons from my scroll and throw them at you. Your job is to dodge. You in?"),
    ],
    'q2_done': [
        ('Son shurikenden nasıl sıyrıldın öyle? Lee görse hemen bir tur daha isterdi!', "How'd you dodge that last shuriken? If Lee had seen that, he'd have called for another round!"),
        ('Bir an durup ellerine baktın ya... Geçmişin aklına gelmese de bugün neler yapabildiğini gördün, %name%. Ben de gördüm.', "You stopped and looked at your hands for a second. Even if you can't remember your past, you saw what you can do today, %name%. So did I."),
        ('Hadi, çay içelim. Bu sefer elimde sadece fincan olacak, söz.', "Come on, let's have tea. I promise the only thing I'll pick up this time is a cup."),
    ],
    'q3_ask': [
        ('Benimle dağlara gelir misin, %name%? Yeni kunaileri parşömene mühürledim. Rüzgârda açınca ne olacak, merak ediyorum.', 'Come to the mountains with me, %name%? I sealed the new kunai into a scroll. I want to see how it opens in a strong wind.'),
        ('Bir de çay aldım. Talim bitince hemen dönmek zorunda değiliz ya.', 'I packed tea, too. We can stay a while after practice.'),
    ],
    'q3_done': [
        ('Hepsi çıktı! Gerçi parşömen az daha uçuyordu. Ucunu tam zamanında tuttun, %name%.', 'Every blade came out! The scroll nearly flew off, though. You caught the end just in time, %name%.'),
        ('Şu sapında işaret olan var ya, ilk dövdüğüm kunai. Al, senin olsun. Elinde nasıl duracağını ocağı yakmadan önce bile düşünmüştüm.', "See the mark on that handle? That's the first kunai I forged. It's yours. I pictured it in your hand before I even lit the forge."),
        ('Bir dahaki sefere buraya sırf seninle çay içmeye gelsem olur mu?', 'Next time, can I come up here just to have tea with you?'),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('İlk Kunai', 'The First Kunai'),
    'j1_story': ('Tenten, Tsunade gibi efsane bir kunoichi olmayı düşlüyor. Silah parşömeni için yeni bıçaklar dövmek istiyor.', 'Tenten dreams of becoming a legendary kunoichi like Tsunade. She wants to forge new blades for her weapon scroll.'),
    'j1_goal': ("Tenten'e 8 demir külçesi getir.", 'Bring Tenten 8 iron ingots.'),
    'j2_title': ('Şafak Talimi', 'Dawn Practice'),
    'j2_story': ("Tenten, Guy Takımı'nın şafak idmanlarını özlüyor. %name% ile parşömenden çıkardığı silahlarla bir sıyrılma talimi yapmak istiyor.", "Tenten misses Team Guy's dawn drills. She wants to see how well %name% can dodge the weapons she summons from her scroll."),
    'j2_goal': ("Sıyrılma talimi için şafakta Tenten'le buluş.", 'Meet Tenten at dawn for dodge training.'),
    'j3_title': ('Dağ Rüzgârı', 'Mountain Wind'),
    'j3_story': ('Tenten, yeni kunailerini mühürlediği parşömeni dağ rüzgârında denemek istiyor. %name% ile baş başa çay içmek için de hazırlık yaptı.', 'Tenten wants to test the scroll holding her new kunai in the mountain wind. She packed tea so she and %name% can spend some time alone.'),
    'j3_goal': ("Tenten'le dağlık bir yere git ve orada onunla konuş.", 'Take Tenten to the mountains and talk to her there.'),
}
NEW = {
    'jealous': [
        ('Hey, %name%! Az önce seni başka bir kızla flört ederken gördüm.', 'Hey, %name%! I just saw you flirting with another girl.'),
        ('Senin yanında gardımı indirmiştim ya... Şimdi bunu düşününce canım yanıyor.', 'I let my guard down around you... Now it hurts to think about that.'),
        ('Hadi, yüzüme bak. Ne diyeceksen senden duymak istiyorum.', 'Come on, look at me. Whatever you have to say, I want to hear it from you.'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Tenten. Seni kırdım, telafi etmek istiyorum.', "I'm sorry, Tenten. I hurt you, and I want to make it up to you."),
    'jealous_c_end': ('Tenten... Bence burada bitirelim.', 'Tenten... I think we should end it here.'),
    'forgive': [
        ('Peki, %name%... Seni affediyorum. Hâlâ canım yanıyor ama bir daha deneyelim.', "Alright, %name%... I forgive you. It still hurts, but let's try again."),
        ('Yarın dükkâna gel, olur mu? Özründe ne kadar ciddi olduğunu görmek istiyorum.', 'Come by the shop tomorrow, okay? I want to see how much you meant that apology.'),
    ],
    'leave': [
        ('Çok kırıldım, %name%. Keşke özrün içimi biraz olsun rahatlatsaydı.', 'You hurt me, %name%. I wish your apology had made me feel even a little better.'),
        ('Seni affedemiyorum. Bitti... Hadi, git artık.', "I can't forgive you. It's over... Please, just go."),
    ],
    'repair_done': [
        ('%name%! Geldin... Sözünü tutman beni sandığımdan çok sevindirdi.', '%name%! You came... It made me happier than I expected to see you keep your word.'),
        ('Hadi, gel yanıma. Çayı koydum, barıştık diye birer fincan içelim!', "Come on, sit with me. I put the tea on. Let's have a cup now that we've made up!"),
    ],
    'breakup_you': ('Tenten, ayrılmak istiyorum. Kararımı verdim.', "Tenten, I want to break up. I've made up my mind."),
    'breakup': [
        ('D-dur... Ciddi misin, %name%?', 'W-wait... Are you serious, %name%?'),
        ('Peki. Çıkarken kapıyı çeker misin?', 'Alright. Could you shut the door on your way out?'),
    ],
    'rival': [
        ('Kız arkadaşın varmış, %name%. Bana o lafları ederken bunu söylemek aklına gelmedi mi?', 'Turns out you have a girlfriend, %name%. Did it never cross your mind to mention her while you were flirting with me?'),
        ('Ben de seni ciddiye almıştım... Neyse, bir daha bana öyle konuşma.', "And here I was taking you seriously... Anyway, don't talk to me like that again."),
    ],
    'open_you': ('Tenten, birlikte kalıp başka insanlarla da görüşsek ne dersin?', 'Tenten, how would you feel about staying together and seeing other people too?'),
    'open_refuse': [
        ('Yok, %name%. Ben seninle baş başa bir hayat istiyorum.', 'No, %name%. I want a life with you, just the two of us.'),
        ('Açık açık sorduğun için sağ ol. Benim cevabım hayır.', 'Thanks for asking me straight. My answer is no.'),
    ],
    'gossip': ('Sevgilinden gizli başkasıyla flört ettiğini duydum, %name%... Senden daha iyisini beklerdim.', "I heard you flirted with someone behind your girlfriend's back, %name%... I expected better from you."),
    'after': [
        ('Hey, %name%, döndüğünden beri dalıp gidiyorsun, az önce beni duymadın bile. Ne oldu?', "Hey, %name%, you've been spacing out since you got back, and just now you didn't even hear me. What happened?"),
        ('Böyle ciddi konuşmak tuhaf geliyor ama... hâlâ benimle olmak istiyor musun?', 'It feels strange to talk this seriously, but... do you still want to be with me?'),
    ],
    'after_stay': [
        ('Oh be, %name%, ben de seninle kalmak istiyorum. Bunu söylerken senin kadar sakin olabilsem keşke!', 'What a relief, %name%, I want to stay with you too. I wish I could sound as calm saying it as you did!'),
        ('Hâlâ bir şeyleri içine atıyorsun, belli. Hadi, gel çay içelim, silahları sonra toplarım.', "I can tell you're still bottling something up. Come on, let's have some tea and I'll put the weapons away later."),
    ],
}
