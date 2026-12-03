"""More recruit roads for the Red Road (26 Nov 2026): the rest of the Akatsuki, the Seven Swordsmen of the Mist and the ones who travel
with the recruits in the story. Drafted by Codex (gpt-6.2-sol, medium) in the format of story_recruits_text.py, checked by hand.
"Whisper" lines are Akari."""

R2A = {
    "yahiko": dict(
        start=[
            ("narrator", "Söylenti seni Kızıl Ova yolundaki eski yağmur sığınağına götürüyor. Yahiko, devrilmiş bir yol taşını kaldırıyor.", "The rumour leads you to an old rain shelter on the road to the Red Plain. Yahiko is setting a fallen waystone upright."),
        ],
        meet=[
            ("rec_yahiko", "Şu taşı bir tut. Yağmur bastırınca mezarın yolunu bulmak zor oluyor.", "Hold this stone a moment. The path to the grave is hard to find when the rain comes down."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Yanımda sana da yer var.", "I am building an organisation against the five villages. There is a place for you with me."),
            ("rec_yahiko", "Nagato ve Konan'la Akatsuki'yi barış için kurduk. Senin teşkilatının ne için kurulduğunu da duymak isterim.", "Nagato, Konan and I founded Akatsuki for peace. I'd like to hear what you're founding yours for."),
            ("rec_yahiko", "Önce toplu mezara kadar benimle yürü. Orada konuşalım.", "First, walk with me to the mass grave. We'll talk there."),
        ],
        task=("Yahiko'ya toplu mezara kadar eşlik et.", "Escort Yahiko to the mass grave."),
        done=[
            ("narrator", "Yahiko mezarın başında durup avucundaki çamuru yağmurda yıkıyor.", "Yahiko stops at the grave and lets the rain wash the mud from his palm."),
        ],
        ask=[
            ("rec_yahiko", "İntikam istediğini anladım. Beş köyden biri yarın konuşmaya gelirse onu dinler misin?", "I understand you want revenge. If one of the five villages comes to talk tomorrow, will you hear them out?"),
        ],
        right=[
            ("\"Dinlerim. Kızımı kaybettiğimde öfkemden başka kimseye kulak vermedim. Bu kez görüşmede sen de ol.\"", "\"I will. When I lost my daughter, my anger was all I listened to. This time, I want you at the talks too.\""),
            ("\"Gelsinler. Önce köylerin arasında kalacak aileler için güvenli geçiş isteyelim. O görüşmeyi sen yürüt.\"", "\"Let them come. First, let's ask for safe passage for the families caught between the villages. You lead that talk.\""),
        ],
        wrong=(
            "\"Önce bir köyü dize getirelim. Ötekiler o zaman barışın değerini anlar. Üçünüzün istediği de buydu. Dört köyü kurtarabiliriz.\"",
            "\"Let's bring one village to its knees first. Then the others will see what peace is worth. That's what you three wanted. We can save four villages.\"",
        ),
        yes=[
            ("rec_yahiko", "Peki, geliyorum. Bir köyün elçisi kapıya gelirse beni çağır.", "All right, I'm coming. If a village sends someone to the door, come get me."),
            ("whisper", "Ben de kapıya baktım, baba. Üçüncü gece her ayak sesini sen sandım. Keşke o kadar beklemeseydim. Senden nefret ediyorum.", "I watched the door too, Dad. On the third night I thought every footstep was yours. I wish I hadn't waited so long. I hate you."),
        ],
        no=[
            ("rec_yahiko", "O bir köyde kimlerin yaşayacağına sen karar verdin bile. Ben yokum.", "You've already decided who gets to live in that one village. I'm out."),
            ("narrator", "Yahiko mezarın öte yanına geçiyor. Dönüş yolunu tek başına yürüyorsun.", "Yahiko crosses to the other side of the grave. You walk back alone."),
        ],
    ),
    "mangetsu": dict(
        start=[
            ("narrator", "Yedi kılıçtan söz eden balıkçı seni gelgitin açığa çıkardığı kayalığa gönderiyor. Mangetsu orada bekliyor.", "A fisherman tells you about seven swords and points you to the rocks exposed at low tide. Mangetsu is waiting there."),
        ],
        meet=[
            ("rec_mangetsu", "Suya dikkat et. Ayağın kayarsa düelloyu baştan alırız.", "Mind the water. If you lose your footing, we'll start the duel over."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Yedi kılıcı da kullanabilen adama geldim.", "I am building an organisation against the five villages. I came for the man who can wield all seven swords."),
            ("rec_mangetsu", "Demek saymayı biliyorsun. Şimdi de dövüşmeyi biliyor musun görelim. Canım yarıya inince dur.", "So you can count. Let's see if you can fight. Stop when I'm down to half health."),
        ],
        task=("Düelloda Mangetsu'nun canını yarıya indir.", "Reduce Mangetsu to half health in a duel."),
        done=[
            ("rec_mangetsu", "Elini zamanında çektin. Suigetsu olsa bir vuruş daha denemek isterdi.", "You pulled back in time. Suigetsu would have wanted one more swing."),
        ],
        ask=[
            ("rec_mangetsu", "Yedi kılıcın hepsini kullandım; kardeşim Suigetsu ise hâlâ birine sahip olmak istiyor. Senin teşkilatında bir kılıcı kimin taşıyacağına neye göre karar verirsin?", "I wielded all seven blades; my brother Suigetsu still wants one of his own. How do you decide who gets to carry a blade in your organisation?"),
        ],
        right=[
            ("\"Kılıcı kullanabilen taşır. Bir zamanlar rütbe uğruna eve dönmedim. Burada kimseye bir unvan için kendini kanıtlatmam.\"", "\"Whoever can wield it gets to carry it. I once stayed away from home for a rank. Here, nobody has to prove themselves for a title.\""),
            ("\"Kimin neye hazır olduğunu sen belirlersin. Suigetsu bir gün kapıma gelirse ona da kendi bileğine güvenebileceği bir sınav ver.\"", "\"You decide who's ready for what. If Suigetsu ever comes to my door, give him a test he can pass on his own skill.\""),
        ],
        wrong=(
            "\"En sadık adamım istediği kılıcı alır. Ötekiler de kime bağlı kalacaklarını öğrenir. Dilersen ilk seçimi sen yaparsın.\"",
            "\"My most loyal man gets his pick of the swords. The others learn where their loyalty belongs. You can have first pick if you like.\"",
        ),
        yes=[
            ("rec_mangetsu", "Güzel. Geliyorum. Kılıç seçmeye sıra gelince beni de çağır.", "Good. I'm coming. Call me when it's time to choose a blade."),
            ("whisper", "Rütbe için bir gün daha kaldın, baba. Şimdi akıl veriyorsun. Midemi bulandırıyorsun.", "You stayed another day for a rank, Dad. Now you're handing out advice. You make me sick."),
        ],
        no=[
            ("rec_mangetsu", "Bir kılıcın hakkını verebilecek el arıyorum. Sen hâlâ kimin önünde eğileceğini soruyorsun.", "I'm looking for a hand that can do a blade justice. You're still asking who should bow to whom."),
            ("narrator", "Mangetsu, suyun kapatmaya başladığı kayalığın öbür ucuna geçiyor.", "Mangetsu crosses to the far end of the rocks as the water begins to cover them."),
        ],
    ),
    "fuguki": dict(
        start=[
            ("narrator", "Balıkçıların fısıldaştığı iri adamı Sis kıyısındaki tuzlu balık ambarında buluyorsun. Fuguki boş kasaların yanında oturuyor.", "You find the big man the fishermen whispered about in a fish storehouse on the Mist coast. Fuguki sits beside the empty crates."),
        ],
        meet=[
            ("rec_fuguki", "Samehada'yı görüp gelen çok olur. Senin derdin ne?", "Samehada draws plenty of visitors. What do you want?"),
            ("you", "Beş köyün karşısına çıkacağım. Kılıcın kadar bildiklerin de işime yarar.", "I'm taking on the five villages. What you know could serve me as well as your sword."),
            ("rec_fuguki", "Öyleyse önce on altı morina getir. Aç karnına pazarlık yapmam.", "Then bring me sixteen cod first. I don't bargain on an empty stomach."),
        ],
        task=("Fuguki'ye 16 morina ver.", "Give Fuguki 16 cod."),
        done=[
            ("rec_fuguki", "On altı. Tamam. Şimdi kimin neyi bilmesi gerektiğini konuşalım.", "Sixteen. Good. Now let's talk about who needs to know what."),
        ],
        ask=[
            ("rec_fuguki", "Sis'te bir sır uğruna kendi adamını gözden çıkarırlardı. Ses'te Gozu da Rinji de Guren'in ekibindeydi. Sırf aynı ekipteyiz diye bildiğin her şeyi bana verir misin?", "In the Mist they'd write off one of their own for a secret. In the Sound, Gozu and Rinji both served in Guren's squad. Would you tell me everything you know just because we're on the same side?"),
        ],
        right=[
            ("\"Her adam işine yetecek kadarını bilir. Kapıma gelen bir haberciye bir anlık dalgınlıkla fazlasını gösterdim. Bedelini ailem ödedi.\"", "\"Each man gets enough to do his job. A moment's carelessness showed a messenger at my door too much. My family paid for it.\""),
            ("\"Bir haberin değerini ikimiz de biliyoruz. Önce senden ne istediğimi ve karşılığında ne vereceğimi konuşuruz.\"", "\"We both know what a piece of information is worth. First we agree on what I want from you and what I'll give in return.\""),
        ],
        wrong=(
            "\"Veririm. Sadakatten emin olmak için herkesin aynı sırları taşıması gerek. Hepimiz birbirimize güvenmek zorunda kalırız.\"",
            "\"I would. Everyone should carry the same secrets to guarantee loyalty. That way we all have to trust each other.\"",
        ),
        yes=[
            ("rec_fuguki", "Peki. Samehada'yla geliyorum. İlk işin şartlarını yolda konuşuruz.", "All right. Samehada and I are coming. We'll talk terms for the first job on the way."),
            ("whisper", "Bir çizik, baba. Annemi kapıya çağırmana bir çizik yetti. Şimdi sır saklamayı biliyorsun. Senden nefret ediyorum.", "A scratch, Dad. One scratch was enough for you to call Mother to the door. Now you know how to keep a secret. I hate you."),
        ],
        no=[
            ("rec_fuguki", "Bütün adamlarına aynı sırrı verirsen birini satın almam yeter. Git de bunu düşün.", "Give every man the same secret and I only need to buy one of them. Go think about that."),
            ("narrator", "Fuguki balık kasasını ayağıyla içeri çekip ambar kapısını kapatıyor.", "Fuguki pulls the fish crate inside with his foot and shuts the storehouse door."),
        ],
    ),
    "raiga": dict(
        start=[
            ("narrator", "Madencilerin anlattığı cenaze seni eski maden yoluna çıkarıyor. Raiga yokuşu Ranmaru sırtında tırmanıyor.", "A funeral the miners spoke of leads you to the old mine road. Raiga climbs the slope with Ranmaru on his back."),
        ],
        meet=[
            ("rec_raiga", "Dur orada. Ranmaru, şu bendin arkasında kaç kişi vardı?", "Hold it. Ranmaru, how many were behind that bend?"),
            ("rec_ranmaru", "Dört haydut ninja, Raiga. Hâlâ oradalar.", "Four rogue ninja, Raiga. They're still there."),
            ("you", "Beş köye karşı adam topluyorum. Sizinle konuşmaya geldim.", "I'm gathering people to fight the five villages. I came to talk to you."),
            ("rec_raiga", "O dördünü yen, Ranmaru biraz dinlensin. Sonra cenaze mi, sohbet mi, bakarız.", "Beat those four and let Ranmaru rest a bit. Then we'll see about a funeral or a chat."),
        ],
        task=("Raiga'nın yolunu kesen 4 haydut ninjayı yen.", "Defeat the 4 rogue ninja blocking Raiga's way."),
        done=[
            ("rec_raiga", "Ses kesildi. Ranmaru, biraz daha dinlen. Şimdi sıra bende.", "It's quiet. Ranmaru, rest a little longer. It's my turn now."),
        ],
        ask=[
            ("rec_raiga", "Sis'in Yedi Kılıç Ustası'ndan birini istiyorsun. Ranmaru sırtımda olacak. Çocuk yolda dur derse ne yaparsın?", "You want one of the Seven Swordsmen of the Mist. Ranmaru will be on my back. What do you do if the boy tells us to stop?"),
        ],
        right=[
            ("\"Dururum. Bir kere kendi işimi çocuğuma verdiğim sözün önüne koydum. O hesabı bir daha ödeyecek kimsem kalmadı.\"", "\"I stop. I once put my own business ahead of a promise I'd made my child. There's nobody left to pay that price for me again.\""),
            ("\"Durup onu dinlerim. Benim göremediğim birini görmüş olabilir. Dinlenmesi gerekiyorsa da yolu ona göre seçeriz.\"", "\"I stop and listen to him. He may have seen someone I missed. If he needs rest, we choose our route accordingly.\""),
        ],
        wrong=(
            "\"Onu üste bırakırız. Sen kılıçlarına bakarsın, nöbetçiler de çocuğa. İkiniz de rahatlarsınız.\"",
            "\"We'll leave him at the base. You can mind your swords and the guards can mind the boy. It'll be easier on you both.\"",
        ),
        yes=[
            ("rec_raiga", "İyi. Kılıçlarımı alıp gelirim. Ranmaru'ya dur derse duyan biri daha olduğunu söyleyeceğim.", "Good. I'll bring my swords. I'll tell Ranmaru there's one more person who'll listen when he says stop."),
            ("whisper", "Beni de sırtında taşıdığın günler vardı, baba. Sonra üç gün dedin ve gelmedin. Keşke ilkini hatırlamasam. Senden nefret ediyorum.", "There were days you carried me on your back too, Dad. Then you said three days and didn't come. I wish I couldn't remember those first days. I hate you."),
        ],
        no=[
            ("rec_raiga", "Nöbetçilerin kendi başına baksın. Ranmaru benimle geliyor. Sen de yolumuzdan çekil.", "Your guards can look after themselves. Ranmaru is coming with me. Get out of our way."),
            ("narrator", "Raiga Ranmaru'nun sırtındaki bağını düzeltiyor ve yokuşu tırmanmaya devam ediyor.", "Raiga adjusts the strap holding Ranmaru to his back and continues up the slope."),
        ],
    ),
    "ranmaru": dict(
        start=[
            ("narrator", "Madencilerin tarif ettiği çocuk eski tartı kulübesinde dinleniyor. Raiga kapıya yaslanmış bekliyor.", "The boy the miners described is resting in the old weighing shed. Raiga waits against the doorframe."),
        ],
        meet=[
            ("rec_ranmaru", "Raiga, dur. Kılıcına uzanmadı. Beni görmeye gelmiş.", "Wait, Raiga. He didn't reach for his sword. He came to see me."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Ne düşündüğünü senden duymak istedim.", "I am building an organisation against the five villages. I wanted to hear what you thought for yourself."),
            ("rec_ranmaru", "Olur. Ama bugün çabuk yoruluyorum. İki altın elma getirir misin? Birini yolda yemek için saklarım.", "All right. But I tire quickly today. Can you bring me two golden apples? I'll save one for the road."),
        ],
        task=("Ranmaru'ya 2 altın elma ver.", "Give Ranmaru 2 golden apples."),
        done=[
            ("narrator", "Ranmaru bir elmayı Raiga'nın taşıdığı çantaya koyuyor. Ötekini iki eliyle tutuyor.", "Ranmaru puts one apple in the bag Raiga carries. He holds the other in both hands."),
        ],
        ask=[
            ("rec_ranmaru", "Ses'te Guren, Yukimaru'yu korumuş. Oysa Orochimaru'yla Kabuto'nun çocukla başka işi varmış. Bir gün ben gözlerimi kullanmak istemezsem beni yanında tutar mısın?", "In the Sound, Guren protected Yukimaru. Orochimaru and Kabuto had other plans for him. If one day I don't want to use my eyes, would you still keep me around?"),
        ],
        right=[
            ("\"Kalabilirsin. Ne gördüğünü söylemeye de susmaya da sen karar verirsin. Sana bu yüzden borç çıkarmam.\"", "\"You can stay. You decide whether to tell us what you see or keep quiet. I won't hold it against you.\""),
            ("\"Sana yatacak bir yer ayırırım. İstersen Raiga'nın yanında dinlenirsin. Bir çocuk güvende olmak için işe yarar olduğunu kanıtlamak zorunda kalmamalı.\"", "\"I'll set aside a place for you to sleep. You can rest beside Raiga if you want. A child shouldn't have to prove they're useful to be safe.\""),
        ],
        wrong=(
            "\"Seni dövüşe sokmam. Güvende olursun. Karşılığında yalnızca senden istediğimizde gözlerini kullanırsın.\"",
            "\"I'll keep you out of the fighting. You'll be safe. All you'll have to do in return is use your eyes when we ask.\"",
        ),
        yes=[
            ("rec_ranmaru", "O zaman gelirim. Ne zaman bakabileceğimi ben söylerim. Raiga'ya da ben anlatırım.", "Then I'll come. I'll tell you when I can look. I'll explain it to Raiga myself."),
            ("whisper", "Annem bir çizik kapattı diye neler yaptılar, baba. Onu o adamın önüne sen çağırdın. Şimdi çocuklara güvenli yer mi buluyorsun? Senden nefret ediyorum.", "Look what they did to Mother for healing a scratch, Dad. You called her out in front of that man. Now you're finding safe places for children? I hate you."),
        ],
        no=[
            ("rec_ranmaru", "O zaman bir gün hayır dediğimde beni kimin koruyacağını biliyorum. Raiga, gidelim.", "Then I know who'll protect me the day I say no. Raiga, let's go."),
            ("narrator", "Raiga diz çöküyor. Ranmaru onun sırtına çıkıyor ve ikisi maden yoluna dönüyor.", "Raiga kneels. Ranmaru climbs onto his back and the two return to the mine road."),
        ],
    ),
    "ameyuri": dict(
        start=[
            ("narrator", "Kıyıda şimşek gördüğünü söyleyen balıkçıyı dinleyip kayalığa çıkıyorsun. Ameyuri, Kiba'yı dizlerine dayamış bekliyor.", "A fisherman tells you where he saw lightning on the coast. You climb to find Ameyuri waiting with Kiba resting against her knees."),
        ],
        meet=[
            ("rec_ameyuri", "Sis'in Yedi Kılıç Ustası'ndan birini arıyormuşsun. Güzel. Öbürleriyle görüşmeye hâlâ vaktin kalır belki.", "I hear you're looking for one of the Seven Swordsmen of the Mist. Good. Maybe you'll still have time to see the others."),
            ("you", "Beş köye savaş açacağım. O yüzden buradayım.", "I'm going to war against the five villages. That's why I'm here."),
            ("rec_ameyuri", "Onlar beklesin. Bir düello. Canım yarıya düşerse dururuz. Düşmezse de eğlenceme bakarım.", "They can wait. A duel. If I'm down to half health, we stop. If I don't get there, I'll enjoy myself."),
        ],
        task=("Düelloda Ameyuri'nin canını yarıya indir.", "Reduce Ameyuri to half health in a duel."),
        done=[
            ("rec_ameyuri", "Ha! Bir ara geri çekileceksin sandım. Güzel dövüştün.", "Ha! For a moment I thought you'd back away. You fought well."),
        ],
        ask=[
            ("rec_ameyuri", "Sancağının altında Kiba'ya diş geçirecek biri çıkarsa onunla kim dövüşecek? Ben mi, bütün teşkilatın mı?", "If someone gives Kiba a real fight under your banner, who gets to fight them? Me or your whole organisation?"),
        ],
        right=[
            ("\"Sen. Bir düelloyu kabul ettiysen sen çağırana kadar kimse araya girmez. Az önceki sözü ikimiz de tuttuk.\"", "\"You. If you've accepted a duel, nobody steps in unless you call. We both kept our word just now.\""),
            ("\"Dövüşü sen seçersin. Ben o köylere kendi hesabım için gidiyorum. Senin karşına kimin çıkacağına da ben karar vermeyeyim.\"", "\"You choose the fight. I'm going after those villages for reasons of my own. You can decide who you want to face.\""),
        ],
        wrong=(
            "\"Kiba'yı riske atmam. Sağlam bir rakip çıkarsa önce adamlarımı gönderirim. Son vuruş senin olur.\"",
            "\"I won't risk Kiba. If a strong opponent shows up, I'll send my men in first. You can have the final blow.\"",
        ),
        yes=[
            ("rec_ameyuri", "Anlaştık. Geliyorum. İlk iyi rakibi bulduğumda da şu konuşmayı hatırla.", "Deal. I'm coming. Remember this conversation when I find my first good opponent."),
            ("whisper", "O gün kaçanların peşine düşmek daha eğlenceliydi, değil mi baba? Eve dönüp benim yüzüme bakmaktan. Senden nefret ediyorum.", "Chasing the men who got away was more fun that day, wasn't it, Dad? More fun than coming home to see me. I hate you."),
        ],
        no=[
            ("rec_ameyuri", "Son vuruşu kendine sakla. Ben dövüşü istedim.", "Keep the last blow. I wanted the fight."),
            ("narrator", "Ameyuri iki kılıcı da alıp kayalığın öte yanına iniyor.", "Ameyuri takes both swords and climbs down the far side of the rocks."),
        ],
    ),
    "kushimaru": dict(
        start=[
            ("narrator", "Ağaçlara takılan ince telden söz eden oduncu seni eski Sis yolu üzerindeki boş nöbet kulübesine gönderiyor.", "A woodcutter mentions fine wire caught in the trees and sends you to an empty guard hut on the old Mist road."),
        ],
        meet=[
            ("rec_kushimaru", "Dur. Bir adım daha atarsan Nuibari'ye takılırsın. Öyle konuşmak daha komik olur gerçi.", "Stop. Another step and you'll catch on Nuibari. It would be funnier to talk that way, come to think of it."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Kılıcını yanımda istiyorum.", "I am building an organisation against the five villages. I want your blade with me."),
            ("rec_kushimaru", "Gündüz herkes Yedi Kılıç Ustası'nı görmek ister. Gece burada kalmaya kaç kişi razı, onu merak ediyorum. Hava kararınca konuşalım.", "In daylight everyone wants to see one of the Seven Swordsmen. I wonder how many care to stay here after dark. Let's talk when night falls."),
        ],
        task=("Kushimaru'yla konuşmak için geceyi bekle.", "Wait until night to speak with Kushimaru."),
        done=[
            ("rec_kushimaru", "Gece oldu. Hâlâ buradasın. Jinpachi olsa çoktan can sıkıntısından gürültü koparmıştı.", "It's night. You're still here. Jinpachi would have made a racket out of boredom by now."),
        ],
        ask=[
            ("rec_kushimaru", "Kanlı Sis'te Nuibari'nin ne yaptığını herkes bilirdi. Kılıcımı mı istiyorsun, Yedi Usta'dan birinin adını mı?", "In the Bloody Mist everyone knew what Nuibari did. Do you want my blade or the name of one of the Seven Swordsmen?"),
        ],
        right=[
            ("\"Kılıcını. İşimi görsün diye çağırdım seni. Yarın biri Nuibari'yi niye çağırdığımı sorarsa cevabı ben veririm.\"", "\"The blade. I came to you because it can do the work I need done. If someone asks tomorrow why I called for Nuibari, I'll answer for it.\""),
            ("\"Nuibari'yi. Ben de uzun süre iz bırakmadan iş gördüm. Sana hedefi söylerim. Kılıcı nasıl kullanacağını sen bilirsin.\"", "\"Nuibari. I spent a long time doing things without leaving a trace. I'll tell you the target. You know how to use the blade.\""),
        ],
        wrong=(
            "\"Adın yeter. Sancağımın altında görün. Nuibari kınında kalırsa köylere daha kolay şart koşarız.\"",
            "\"Your name is enough. Show yourself beneath my banner. With Nuibari sheathed, we can dictate terms to the villages more easily.\"",
        ),
        yes=[
            ("rec_kushimaru", "Öyleyse Nuibari de geliyor. Ucu bir şeye takılırsa elini sürme.", "Then Nuibari is coming too. If the tip catches on something, keep your hands off it."),
            ("whisper", "Bir iğne kadar çizikti, baba. Annemin eli elindeydi. Kapıdaki adam baktı. O anı senden söküp atabilsem keşke. Senden nefret ediyorum.", "It was a scratch no bigger than a needle, Dad. Mother's hand was in yours. The man at the door watched. I wish I could tear that moment out of you. I hate you."),
        ],
        no=[
            ("rec_kushimaru", "Sancağına adımı işleyecek bir terzi bul. Benim iğnem o işe gelmez.", "Find a tailor to stitch my name onto your banner. My needle won't do that job."),
            ("narrator", "Kushimaru teli toplarken kulübenin önündeki karanlıkta ince bir parıltı görüyorsun.", "As Kushimaru gathers his wire, you catch a faint gleam in the darkness outside the hut."),
        ],
    ),
    "jinin": dict(
        start=[
            ("narrator", "Çatlayan kalkanları anlatan kervancı seni taş ocağına yolluyor. Jinin bir kayanın yanında Kabutowari'yi inceliyor.", "A caravaner tells you about split shields and sends you to the quarry. Jinin is inspecting Kabutowari beside a rock."),
        ],
        meet=[
            ("rec_jinin", "Taş'tan dört genin aşağıda bekliyor. Bir türlü yollarına gitmediler.", "Four Stone genin are waiting down below. They won't move on."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Savunma kırmayı bilen birine ihtiyacım var.", "I am building an organisation against the five villages. I need someone who knows how to break a defence."),
            ("rec_jinin", "Önce o dördünü yen. Kendi işini görebilen biriyle konuşurum.", "Beat those four first. I'll talk to someone who can handle their own work."),
        ],
        task=("Taş Köyü'nden 4 genini yen.", "Defeat 4 Stone genin."),
        done=[
            ("rec_jinin", "Dördü de gitti. Kabutowari'ye iş düşmedi. İyi.", "All four are gone. Kabutowari had no work to do. Good."),
        ],
        ask=[
            ("rec_jinin", "Sis bana Yedi Usta'dan biri dedi. Kabutowari'nin işi zırh kırmak. Sen beni hangi işe çağıracaksın?", "The Mist called me one of the Seven. Kabutowari breaks armour. What work will you call me for?"),
        ],
        right=[
            ("\"Adamlarımı durduran bir savunma varsa ilk sana gelirim. Nereden açılacağını sen söylersin.\"", "\"If a defence stops my men, I'll come to you first. You tell me where to break it open.\""),
            ("\"Beş köyün yoluma çıkaracağı en sağlam hattı sana bırakırım. Bir gedik istiyorum. Onu açan adamın hakkını da herkes bilecek.\"", "\"I'll leave the toughest line the five villages put in my way to you. I want a breach. Everyone will know who made it.\""),
        ],
        wrong=(
            "\"En sert yeri kalabalıkla aşarız. Sen arkada kalan direnişi toplarsın. Kabutowari'yi de asıl savaş için korumuş oluruz.\"",
            "\"We'll use numbers to take the toughest ground. You can mop up what's left. That way we save Kabutowari for the real battle.\"",
        ),
        yes=[
            ("rec_jinin", "İşte buna iş derim. Geliyorum. Kırılacak yeri kendi gözümle göreceğim.", "That's work worth doing. I'm coming. I'll see what needs breaking with my own eyes."),
            ("whisper", "Kapıyı kırdıklarında evde yoktun, baba. Üçüncü geceydi. Bunu sana her gün söylesem yine az.", "You weren't home when they broke down the door, Dad. It was the third night. I could tell you every day and it would still be too little."),
        ],
        no=[
            ("rec_jinin", "Sana artığını toplayacak biri lazım. Kabutowari'yi de beni de boşuna çağırdın.", "You need someone to clean up after you. You called for Kabutowari and me for nothing."),
            ("narrator", "Jinin baltasını ve çekicini alıp ocağın yukarı yoluna çıkıyor.", "Jinin picks up his axe and hammer and takes the upper road out of the quarry."),
        ],
    ),
    "jinpachi": dict(
        start=[
            ("narrator", "Bir patlama sesi duyulduğu söylenen kuru dere yatağına iniyorsun. Jinpachi kıyıdaki taşları tekmeliyor.", "You descend into a dry streambed where someone heard an explosion. Jinpachi is kicking stones along the bank."),
        ],
        meet=[
            ("rec_jinpachi", "Kushimaru'yu arıyorsan yanlış geldin. Benim olduğum yeri duymak için kulağını yere dayamana gerek yok.", "If you're looking for Kushimaru, wrong place. You don't need to put your ear to the ground to hear where I am."),
            ("you", "Shibuki'yi arıyorum. Beş köye savaş açacak bir teşkilat kuruyorum.", "I'm looking for Shibuki. I'm building an organisation to wage war on the five villages."),
            ("rec_jinpachi", "Önce yirmi dört kemik getir. Şu taşların üstüne dizerim. Atış taliminde taş vurup durmaktan sıkıldım.", "Bring me twenty-four bones first. I'll line them up on these rocks. I'm tired of hitting the same stones in practice."),
        ],
        task=("Jinpachi'ye 24 kemik ver.", "Give Jinpachi 24 bones."),
        done=[
            ("rec_jinpachi", "Yirmi dört. Hah! Şimdi her isabette bir şey kırılacak.", "Twenty-four. Ha! Now something will break with every hit."),
        ],
        ask=[
            ("rec_jinpachi", "Sis'in Yedi Kılıç Ustası arasında Shibuki'yi sessizlik için çağıran çıkmadı. Sen ilk patlamayı duyunca ne yapacaksın?", "Nobody called for Shibuki among the Seven Swordsmen of the Mist when they wanted quiet. What will you do when you hear the first blast?"),
        ],
        right=[
            ("\"Açtığın yerden ilerlerim. Beş köy bu kez karşılarında bir teşkilat görecek. İlk haberi de senden alsınlar.\"", "\"I'll go through the opening you make. This time the five villages will see an organisation standing against them. Let them hear it from you first.\""),
            ("\"Adamlarımı iş başlamadan uyarırım. Sen Shibuki'yi savurunca onlara kenara çekilmeyi öğretmek için geç olur.\"", "\"I'll warn my people before the job starts. Once you swing Shibuki, it'll be too late to teach them to stand clear.\""),
        ],
        wrong=(
            "\"Gürültüyü son ana saklarız. Çoğu işte Shibuki'yi sıradan kılıç gibi kullanırsın. Böylece kimse gelişimizi duymaz. Ara sıra da dilediğin gibi patlatırsın.\"",
            "\"We'll save the noise for the last moment. Most of the time you can use Shibuki like an ordinary sword, so nobody hears us coming. Every now and then you can blow things up as you please.\"",
        ),
        yes=[
            ("rec_jinpachi", "Güzel! Geliyorum. İlk sesi duyduğunda başını kaldır da açtığım yeri gör.", "Good! I'm coming. When you hear that first blast, look up and see what I opened for you."),
            ("whisper", "Kapı kırılınca çıkan sesi hâlâ duyuyorum, baba. Sen o gece ne duydun? Övgü mü? Senden nefret ediyorum.", "I can still hear the door breaking, Dad. What did you hear that night? Praise? I hate you."),
        ],
        no=[
            ("rec_jinpachi", "Sıradan kılıç istiyorsan bir demirciye git. Shibuki'yi susturacak adamı daha görmedim.", "If you want an ordinary sword, go to a smith. I've yet to meet the man who can silence Shibuki."),
            ("narrator", "Jinpachi kemikleri tek tek taşların üzerine diziyor. Konuşmayı bitirmiş.", "Jinpachi lines the bones up on the rocks one by one. He's done talking."),
        ],
    ),
    "chojuro": dict(
        start=[
            ("narrator", "Hiramekarei'yi gördüğünü söyleyen kayıkçı seni Sis'e giden eski iskeleye götürüyor. Chojuro suya bakıyor.", "A boatman who saw Hiramekarei takes you to the old landing on the way to the Mist. Chojuro is watching the water."),
        ],
        meet=[
            ("rec_chojuro", "Ah, buyurun. Bir an Mei Hanım'ın adamlarından biri sandım sizi.", "Oh, hello. For a moment I thought you were one of Lady Mei's people."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Kılıcına ihtiyacım var.", "I am building an organisation against the five villages. I need your sword."),
            ("rec_chojuro", "Böyle bir şeye hemen cevap veremem. Lütfen yarım dakika burada bekleyin. Düşünmem gerek.", "I can't answer something like that right away. Please wait here for half a minute. I need to think."),
        ],
        task=("Chojuro'nun kararını 30 saniye bekle.", "Wait 30 seconds for Chojuro's decision."),
        done=[
            ("rec_chojuro", "Beklediğiniz için sağ olun. Sanırım asıl sormak istediğim şeyi buldum.", "Thank you for waiting. I think I know what I really want to ask."),
        ],
        ask=[
            ("rec_chojuro", "Mei Hanım Sis'i Kanlı Sis günlerinden çıkarmaya çalıştı. Yedi Kılıç Ustası'ndan biri olarak benim de payım olsun istiyorum. Hiramekarei'yi köyümün halkını korumak için çekersem önümde durur musunuz?", "Lady Mei worked to bring the Mist out of its Bloody Mist days. As one of the Seven Swordsmen, I want to do my part. If I draw Hiramekarei to protect my village's people, will you stand in my way?"),
        ],
        right=[
            ("\"Yolunu açarım. Önce halkı çıkarırsın. Ben o kapının önünde bir çocuğun babasını beklemesinin ne demek olduğunu biliyorum.\"", "\"I'll clear the way for you. Get the people out first. I know what it means for a child to wait at that door for her father.\""),
            ("\"Kılıcın sende, karar da sende. Sis'e yürüme emri verirsem Mei'yle konuşmak için karşıma ilk sen çık. Seni dinlerim.\"", "\"The blade is yours, and so is the choice. If I give the order to march on the Mist, be the first to come to me about speaking with Mei. I'll listen.\""),
        ],
        wrong=(
            "\"Köyünü korumak zorunda kalma diye seni başka cepheye yollarım. Sis'te ne yapılacağına da ben karar veririm. Böylece ikimiz de işimize bakarız.\"",
            "\"I'll send you to another front so you won't have to defend your village. I'll decide what happens in the Mist. That way we can both get on with our jobs.\"",
        ),
        yes=[
            ("rec_chojuro", "Peki. Sizinle gelirim. Sis'in halkı tehlikeye girerse Hiramekarei'yi onlar için çekeceğim.", "All right. I'll come with you. If the people of the Mist are in danger, I will draw Hiramekarei for them."),
            ("whisper", "Yarım dakika bekledin, baba. Keşke üçüncü gün eve dönmek de o kadar kolay gelseydi. Senden nefret ediyorum.", "You waited half a minute, Dad. I wish coming home on the third day had felt that easy. I hate you."),
        ],
        no=[
            ("rec_chojuro", "Ben o kararı size bırakamam. Köyüme dönüyorum.", "I can't leave that decision to you. I'm going back to my village."),
            ("narrator", "Chojuro Hiramekarei'yi sırtına alıp iskeleden ayrılıyor.", "Chojuro lifts Hiramekarei onto his back and leaves the landing."),
        ],
    ),
    "kinkaku": dict(
        start=[
            ("narrator", "Altın Kardeş'i gördüğü söylenen çoban seni Bulut yolundaki çıplak sırta çıkarıyor. Kinkaku tepede bekliyor.", "A shepherd said to have seen the Gold Brother leads you to a bare ridge on the Cloud road. Kinkaku waits at the top."),
        ],
        meet=[
            ("rec_kinkaku", "Eski Bulut'un Altın ve Gümüş Kardeşleri'ni mi arıyorsun? Ginkaku'yu sonra ararsın. Karşında ben varım.", "Looking for the Gold and Silver Brothers of the old Cloud? Look for Ginkaku later. You've got me in front of you."),
            ("you", "Beş köye savaş açacağım. Senin de gelmeni istiyorum.", "I'll wage war on the five villages. I want you to come too."),
            ("rec_kinkaku", "Ginkaku'yla Kyubi'nin etini yedik. Sen de burada öylece dikilip bana savaş anlatıyorsun. Gel dövüşelim. Canımı yarıya indir de seni dinleyeyim.", "Ginkaku and I ate the Nine-Tails' flesh. And you're standing there telling me about war. Come fight. Get me to half health and I'll hear you out."),
        ],
        task=("Düelloda Kinkaku'nun canını yarıya indir.", "Reduce Kinkaku to half health in a duel."),
        done=[
            ("rec_kinkaku", "Hah! Sonunda Bulut'un ezberlettiği laflardan daha iyi bir şey gösterdin.", "Ha! Finally you showed me something better than the lines the Cloud teaches people to recite."),
        ],
        ask=[
            ("rec_kinkaku", "Ginkaku karşımıza çıkıp benimle omuz omuza dövüşmek isterse ne yapacaksın? Bize de ayrı ayrı emir mi okuyacaksın?", "If Ginkaku shows up and wants to fight at my side, what will you do? Read out separate orders for each of us?"),
        ],
        right=[
            ("\"Yan yana dövüşürsünüz. Karşımıza hangi köyün çıkacağını ben söylerim. Ginkaku'yla nasıl dövüşeceğine sen karar verirsin.\"", "\"You fight side by side. I'll tell you which village we're up against. You decide how you fight with Ginkaku.\""),
            ("\"Ginkaku gelirse onunla da yüz yüze konuşurum. Kendi isteğiyle gelirse yerini senin yanında bulur. Kardeşini emirle senden ayırmam.\"", "\"If Ginkaku comes, I'll speak to him face to face. If he joins of his own accord, his place is beside you. I won't order your brother away from you.\""),
        ],
        wrong=(
            "\"İkinizi ayrı cephelere koyarım. Bulut'un iki efsanesi iki ayrı köyü korkutur. Sonra zaferi birlikte kutlarsınız.\"",
            "\"I'll put you on separate fronts. Two legends of the Cloud can scare two different villages. You'll celebrate the victory together afterwards.\"",
        ),
        yes=[
            ("rec_kinkaku", "İşte şimdi konuşmaya başladın. Geliyorum. Ginkaku çıkagelirse de yanımdaki yeri boş tut.", "Now you're talking. I'm coming. If Ginkaku turns up, keep the place beside me open."),
            ("whisper", "Kardeşleri ayırmayacakmışsın. Annemle beni ayıranlara kapıyı sen açtın, baba. Bir gün daha kaldın. Senden nefret ediyorum.", "You won't split up brothers, will you? You opened the door for the people who split Mother and me apart, Dad. You stayed one more day. I hate you."),
        ],
        no=[
            ("rec_kinkaku", "Zaferini tek başına kutlarsın. Altın'la Gümüş'ü hangi cepheye süreceğine sen karar veremezsin.", "You can celebrate your victory alone. You don't get to decide which front Gold and Silver fight on."),
            ("narrator", "Kinkaku sırttan aşağı iniyor. Yol boyunca kahkahası duyuluyor.", "Kinkaku heads down the ridge. His laughter carries along the road."),
        ],
    ),
}

R2B = {
    "ginkaku": dict(
        start=[
            ("narrator", "Bulut yolunda herkes aynı yıkık karakolu gösteriyor. Ginkaku, devrilmiş sancağın direğine oturmuş.", "Along the Cloud road, everyone points you to the same ruined outpost. Ginkaku sits on the fallen flagpole."),
        ],
        meet=[
            ("rec_ginkaku", "Altın ve Gümüş Kardeşler'i arıyorsan Gümüş karşında. Kinkaku'yu ne yapacaksın?", "If you are looking for the Gold and Silver Brothers, Silver is right here. What do you want with Kinkaku?"),
            ("you", "Beş köye savaş açacağım. İkinize de yer var.", "I will wage war on the five villages. There is room for both of you."),
            ("rec_ginkaku", "Dokuz Kuyruk'un etini yediğimizi duyan titrerdi. Şu dört Bulut genini hikâyeyi eksik dinlemiş.", "People used to shake when they heard we ate the Nine-Tails' flesh. Those four Cloud genin must have missed that part."),
            ("rec_ginkaku", "Hadi, dördünü de yen. Savaş lafı ağzına yakışıyor mu görelim.", "Go on, beat all four. Let's see if you have any business talking about war."),
        ],
        task=("4 Bulut geninini yen.", "Defeat 4 Cloud genin."),
        done=[
            ("rec_ginkaku", "Hah! Şimdi Bulut'a dönüp kimin önüne çıktıklarını anlatsınlar.", "Ha! Let them go back to the Cloud and tell everyone whose path they crossed."),
        ],
        ask=[
            ("rec_ginkaku", "Kinkaku'yla aynı cepheye girersem ikimizin başına bir komutan mı dikeceksin?", "If Kinkaku and I take the same front, are you going to put a commander over us?"),
        ],
        right=[
            ("\"Bulut cephesini size veririm. Orada kimin önden gideceğine ikiniz karar verirsiniz.\"", "\"I will give you the Cloud front. You two decide who goes in first.\""),
            ("\"Beş köyden hesabımı soracağım. Hedefi beraber seçeriz. Dövüş başladığında kardeşinle bildiğiniz gibi davranırsınız.\"", "\"I mean to settle my score with the five villages. We choose the target together. Once the fighting starts, you and your brother do what you do best.\""),
        ],
        wrong=(
            "\"İkinize ayrı cephe veririm. Böylece beş köy birden adınızı duyar.\"",
            "\"I will put you on separate fronts. That way all five villages will hear your names at once.\"",
        ),
        yes=[
            ("rec_ginkaku", "İşte bunu Kinkaku'ya anlatırım. Ben varım. Bulut'u bize bırak.", "Now that's something I can take to Kinkaku. I'm in. Leave the Cloud to us."),
            ("whisper", 'Kardeşinden ayrılmıyor. Sen bir rütbe için bizden ayrıldın, baba. Senden nefret ediyorum.', 'He stays with his brother. You left us for a promotion, Dad. I hate you.'),
        ],
        no=[
            ("rec_ginkaku", "İkimizi ayırıp da korkacağımızı mı sandın? Sen kork. Bir gün ikimizi birden karşında bulursun.", "Did you think splitting us up would scare us? You should be scared. One day you might find both of us standing against you."),
            ("narrator", "Ginkaku direkten atlayıp Bulut yoluna iniyor.", "Ginkaku jumps off the pole and heads down to the Cloud road."),
        ],
    ),
    "dosu": dict(
        start=[
            ("narrator", "Söylenti seni kuru su kemerine götürüyor. Dosu, kemerin altında yoldan geçenleri dinliyor.", "The rumour leads you to a dry aqueduct. Beneath an arch, Dosu listens to the people passing on the road."),
        ],
        meet=[
            ("rec_dosu", "Olduğun yerde kal. Ayak sesinden tek geldiğini anladım.", "Stay where you are. Your footsteps told me you came alone."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Ses'ten birini arıyorum.", "I am forming an organisation against the five villages. I am looking for someone from the Sound."),
            ("rec_dosu", "Orochimaru da bize görev verdi. Sasuke'yi sınadığını sonradan anladık.", "Orochimaru gave us a mission too. It took us a while to realise he was testing Sasuke."),
            ("rec_dosu", "Geceye kadar bekle. Yol boşalınca teklifini dinlerim.", "Wait until nightfall. I will hear your offer when the road clears."),
        ],
        task=("Gece olana kadar bekle.", "Wait until nightfall."),
        done=[
            ("narrator", "Son araba da geçiyor. Gece çökünce kemerin altında yalnız su damlalarının sesi kalıyor.", "The last cart passes. By nightfall, only the sound of dripping water remains under the arch."),
            ("rec_dosu", "Şimdi sesini alçaltmana gerek yok.", "You can speak up now."),
        ],
        ask=[
            ("rec_dosu", "Yahiko, Nagato ve Konan'la ilk Akatsuki'yi barış için kurdu. Sen savaş diyorsun.", "Yahiko founded the first Akatsuki with Nagato and Konan to make peace. You say you want war."),
            ("rec_dosu", "Peki beni göreve yolladığında işin asıl amacını kim bilecek?", "When you send me on a mission, who will know what it's really for?"),
        ],
        right=[
            ("\"Sen bileceksin. Beş köyün düzenini yıkmak istiyorum. Vereceğim her görevin buna nasıl hizmet ettiğini açıkça söylerim.\"", "\"You will. I want to tear down the five villages' order. I will tell you exactly how each mission serves that aim.\""),
            ("\"Seni birini sınamak için gönderirsem kimin gücünü ölçtüğümüzü baştan bilirsin. Planı duyduktan sonra kararını verirsin.\"", "\"If I send you to test someone, you will know whose strength we are measuring from the start. You can decide once you hear the plan.\""),
        ],
        wrong=(
            "\"Görevi bitirince bütün planı anlatırım. O zamana kadar bildiklerin işini görmeye yeter.\"",
            "\"I will tell you the whole plan when the mission is done. Until then, you will know enough to do your job.\"",
        ),
        yes=[
            ("rec_dosu", "Güzel. İlk görevi anlatırken en başından başla. Geliyorum.", "Good. When you brief me on the first mission, start at the beginning. I am coming."),
            ("whisper", 'Bana da üç gün dedin, baba. Dördüncü günü niye orada geçirdiğini eve döndüğünde kime anlattın? İkimiz de yoktuk.', 'You told me three days, Dad. Who did you tell about that fourth day when you got home? We were both gone.'),
        ],
        no=[
            ("rec_dosu", "Emri baştan, gerçeği iş bitince. Bu düzeni Ses'ten biliyorum.", "Orders up front, truth after the job. I know how that works from the Sound."),
            ("narrator", "Dosu kemerin gölgesine çekiliyor. Gittiğini ayak sesinden bile anlayamıyorsun.", "Dosu slips into the shadow of the arch. You don't even hear his footsteps as he leaves."),
        ],
    ),
    "zaku": dict(
        start=[
            ("narrator", "Yolcuların sözünü ettiği patlama eski taş ocağından geliyor. Zaku, sırtını kırık bir sütuna dayamış.", "The blast the travellers mentioned came from the old quarry. Zaku leans against a broken pillar."),
        ],
        meet=[
            ("rec_zaku", "Bir adım daha at da avucumdaki deliklerin ne işe yaradığını gör.", "Take another step and find out what the holes in my palms are for."),
            ("you", "Beş köye savaş açacağım. Gücünü kendi tarafımda istiyorum.", "I will wage war on the five villages. I want your strength on my side."),
            ("rec_zaku", "Orochimaru da ellerimin işe yarayacağını biliyordu. Sen ne yapabiliyorsun?", "Orochimaru knew what these hands were good for too. What can you do?"),
            ("rec_zaku", "Ocağın dibinde üç haydut ninja var. Üçünü de indir. Sonra kimin kimin tarafında olacağını konuşuruz.", "There are three rogue ninja down in the quarry. Take all three down. Then we can talk about who's on whose side."),
        ],
        task=("3 haydut ninjayı yen.", "Defeat 3 rogue ninja."),
        done=[
            ("rec_zaku", "Fena değildi. Sonuncuyu ben daha çabuk indirirdim.", "Not bad. I'd have dropped the last one faster."),
        ],
        ask=[
            ("rec_zaku", "Bir kolum dövüş ortasında giderse ne yaparsın? Beni gözden çıkarıp sağlam birini mi bulursun?", "What do you do if one of my arms goes in the middle of a fight? Write me off and find someone in one piece?"),
        ],
        right=[
            ("\"Ayakta kalırsan nasıl dövüşebileceğini senden duyarım. Gerekirse planı orada değiştiririm.\"", "\"If you are still standing, I'll ask you how you can fight. I'll change the plan on the spot if I have to.\""),
            ("\"Çıkman gerekirse seni oradan alırız. Döndüğünde yerin durur. Gücünü baştan kanıtlaman gerekmez.\"", "\"If you need out, we'll get you out. Your place will be there when you return. You won't have to prove yourself all over again.\""),
        ],
        wrong=(
            "\"Kolların tamamen iyileşene kadar seni cepheden alır, üsse nöbete koyarım. Bunu ben kararlaştırırım.\"",
            "\"I would pull you from the front and put you on guard duty until both arms heal completely. That would be my call.\"",
        ),
        yes=[
            ("rec_zaku", "Hah! Aklında olsun. Bir kolumla da iş bitiririm. Varım.", "Ha! Keep that in mind. I can finish a fight with one arm. I'm in."),
            ("whisper", 'Senin elinde küçücük bir çizik vardı, baba. Annemi kapıya çağırdın. O adamın neye baktığını bir kere bile düşünmedin.', 'You had a tiny scratch on your hand, Dad. You called Mother to the door. You never once thought about what that man was watching.'),
        ],
        no=[
            ("rec_zaku", "Bir kolum aksadı diye nöbetçi mi oldum? O kapıda kendin dikil.", "One arm gives out and I'm a guard now? Stand at your own damn door."),
            ("narrator", "Zaku avucunu bir kez açıp kapıyor, sonra taş ocağının öbür yamacına çıkıyor.", "Zaku opens and closes his palm once, then climbs the far side of the quarry."),
        ],
    ),
    "kin": dict(
        start=[
            ("narrator", "Eski hanın avlusunda geceleri ince bir çınlama duyuluyormuş. Kin'i kuyunun başında buluyorsun.", "They say a faint ringing carries from the old inn's courtyard at night. You find Kin by the well."),
        ],
        meet=[
            ("rec_kin", "Başını çevirmen yetti. İğnenin nereden geldiğini çoktan kaçırdın.", "One turn of your head was enough. You've already missed where the needle came from."),
            ("you", "Ses'teki hünerini beş köye karşı kullanmanı istiyorum.", "I want you to use what you learned in the Sound against the five villages."),
            ("rec_kin", "Önce bir çan getir. Şu avluda bir çınlamanın insanı nereye baktırdığını göstereyim.", "Bring me a bell first. I'll show you where one ring can make someone look in this courtyard."),
        ],
        task=("Kin'e 1 çan ver.", "Give Kin 1 bell."),
        done=[
            ("narrator", "Kin çana hafifçe vuruyor. Sesi izlerken kuyunun öbür yanındaki iğneyi fark ediyorsun.", "Kin taps the bell. As you follow the sound, you spot the needle on the far side of the well."),
            ("rec_kin", "Gözün yine geç kaldı.", "Your eyes were late again."),
        ],
        ask=[
            ("rec_kin", "Bir çatışmada bana ne zaman saldıracağımı da söyleyecek misin? Ben iğneyi ne zaman atacağımı bilirim.", "Are you going to tell me when to strike in a fight, too? I know when to throw my needles."),
        ],
        right=[
            ("\"Hedefi konuşuruz. Karşındakinin ne zaman açık verdiğini sen görürsün. O an senin.\"", "\"We will agree on the target. You will see when they leave an opening. That moment is yours.\""),
            ("\"Beş köye karşı senin hünerine ihtiyacım var. İşareti sen ver. Biz hamlemizi ona uydururuz.\"", "\"I need your skill against the five villages. You give the signal. The rest of us will time our move to yours.\""),
        ],
        wrong=(
            "\"Sen çanla dikkatlerini dağıt. Asıl saldırının zamanını önden gidenler belirlesin.\"",
            "\"Use the bell to distract them. Let the people up front decide when the real attack begins.\"",
        ),
        yes=[
            ("rec_kin", "İyi. Gelirim. İlk çanı duyduğunda gözün bende olsun.", "Good. I'll come. Keep your eyes on me when you hear the first ring."),
            ("whisper", 'Kapıda biri vardı, baba. Annem açmadan önce sesini duydun. Keşke bir kere de bana öyle kulak verseydin. Senden nefret ediyorum.', 'Someone was at the door, Dad. You heard him before Mother opened it. I wish you had listened to me like that even once. I hate you.'),
        ],
        no=[
            ("rec_kin", "Çan çalıp kenara çekilecek birini arıyorsan iğnelerimi niye sordun?", "If you want someone to ring a bell and step aside, why did you ask about my needles?"),
            ("narrator", "Kin kuyunun taşından iğnesini çekip avludan çıkıyor.", "Kin pulls her needle from the stone rim of the well and leaves the courtyard."),
        ],
    ),
    "yoroi": dict(
        start=[
            ("narrator", "Söylenti seni eski sınav salonunun arka odasına götürüyor. Yoroi, eldivenlerini dizine sermiş.", "The rumour leads you to a back room in the old examination hall. Yoroi has his gloves laid out across his knee."),
        ],
        meet=[
            ("rec_yoroi", "Elimi sıkmana gerek yok. Sasuke de çakrasının ne kadar çabuk tükeneceğini bilmiyordu.", "There is no need to shake my hand. Sasuke didn't know how quickly his chakra could run out either."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Yakın dövüşte yaptığın işi biliyorum.", "I am forming an organisation against the five villages. I know what you can do up close."),
            ("rec_yoroi", "Kabuto konuşmadan önce beklemeyi bilir. Sen de şurada otuz saniye bekle. Ben söyleyene kadar yaklaşma.", "Kabuto knows how to wait before he speaks. Wait over there for thirty seconds. Don't come closer until I say so."),
        ],
        task=("Yoroi'nin yanında 30 saniye bekle.", "Wait beside Yoroi for 30 seconds."),
        done=[
            ("rec_yoroi", "Tamam. Şimdi konuşabiliriz.", "All right. Now we can talk."),
        ],
        ask=[
            ("rec_yoroi", "Çakrasını çektiğim biri ayakta zor duruyor diyelim. Onu sorguya mı ayırırsın, yoksa hemen bir sonraki hedefe mi geçeriz?", "Say someone can barely stand after I drain their chakra. Do you set them aside for questioning, or do we move straight to the next target?"),
        ],
        right=[
            ("\"Aradığımız bilgiyi biliyorsa sağ kalması işimize yarar. O noktada çekilmene sen karar verirsin.\"", "\"If they know what we are after, we need them alive. You decide when to break contact.\""),
            ("\"Kimi sağ istediğimi göreve çıkmadan söylerim. Ötekilerle uğraşırken elini ne zaman çekeceğini sen belirlersin.\"", "\"I'll tell you before the mission who I want alive. With the others, you decide when to take your hand away.\""),
        ],
        wrong=(
            "\"Her seferinde son damlasına kadar çek. Bir şey öğrenmemiz gerekirse başkasını buluruz.\"",
            "\"Drain every last drop, every time. If we need information, we will find someone else.\"",
        ),
        yes=[
            ("rec_yoroi", "İşe yarar bir cevap. Katılıyorum. İlk görevden önce kimi aradığımızı söyle.", "A practical answer. I'll join. Before the first mission, tell me who we're after."),
            ("whisper", "Annemin kanını da işe yarıyor diye aldılar, baba. O adam kapıdayken elini uzatan sendin. Senden nefret ediyorum.", "They took Mother's blood because they had a use for it, Dad. You were the one who held your hand out while that man stood at the door. I hate you."),
        ],
        no=[
            ("rec_yoroi", "Bir tek ne zaman duracağını bilmeyenler son damlayı ister. İşimiz olmaz.", "Only people who don't know when to stop insist on the last drop. We have no business together."),
            ("narrator", "Yoroi eldivenlerini takıp yan kapıdan çıkıyor.", "Yoroi puts on his gloves and leaves through the side door."),
        ],
    ),
    "misumi": dict(
        start=[
            ("narrator", "Tüccarların tarif ettiği dar geçit eski bir erzak deposuna açılıyor. Misumi rafların arasından çıkıyor.", "The narrow passage the merchants described opens into an old storehouse. Misumi steps out from between the shelves."),
        ],
        meet=[
            ("rec_misumi", "Ön kapıya bakıp durma. Omzumu çıkarınca şu aralıktan da geçebiliyorum.", "Stop watching the front door. I can fit through that gap once I slip my shoulder out."),
            ("you", "Beş köyün içine adam sokmam gerekecek. Kabuto'yla çalıştığını biliyorum.", "I will need people inside the five villages. I know you worked with Kabuto."),
            ("rec_misumi", "Önce on altı ip getir. Şu aralığa bir çanlı düzenek kuracağım. Dönüşte arkamdan biri girerse duyarım.", "Bring sixteen lengths of string first. I'll rig a bell across that gap. If anyone follows me in on my way back, I'll hear them."),
        ],
        task=("Misumi'ye 16 ip ver.", "Give Misumi 16 string."),
        done=[
            ("rec_misumi", "On altı. Yeter. Şimdi giriş kadar çıkışı da düşünen biriyle konuşalım.", "Sixteen. Enough. Now let's see if you give as much thought to getting out as you do to getting in."),
        ],
        ask=[
            ("rec_misumi", "Sis'te Yedi Kılıç Ustası'nın unvanı hâlâ ağırlığını koruyor. Kanlı Sis'i hatırlayanlar kılıçları da unutmadı.", "In the Mist, the title of Seven Ninja Swordsmen still carries weight. Those who remember the Bloody Mist remember the swords too."),
            ("rec_misumi", "Orada kimliğim açığa çıkarsa raporu tamamlamamı mı beklersin?", "If my cover is blown there, do you expect me to finish the report?"),
        ],
        right=[
            ("\"Elindeki bilgiyle dönersin. Sis'e yeniden girmek gerekirse başka bir yol bulurum.\"", "\"Come back with what you have. If we have to get into the Mist again, I will find another way.\""),
            ("\"Çıkışı baştan kararlaştırırız. Kimliğin açığa çıkarsa seni orada karşılarım. Raporu yolda verirsin.\"", "\"We agree on an exit beforehand. If your cover is blown, I will meet you there. You can give me your report on the way.\""),
        ],
        wrong=(
            "\"Kimliğin açığa çıkarsa yüzünü değiştirip devam edersin. Yarım raporla köylere savaş açamam.\"",
            "\"If your cover is blown, change your face and carry on. I cannot go to war against the villages on half a report.\"",
        ),
        yes=[
            ("rec_misumi", "İyi. Çıkışı görürsem içeri girerim. Katılıyorum.", "Good. If I can see a way out, I'll go in. I'm in."),
            ("whisper", 'Kendine yeni bir yüz buldun, baba. Ben o kapıda eskisini bekledim. Hangisine bakarsam bakayım senden nefret ediyorum.', 'You found yourself a new face, Dad. I waited at that door for the old one. I hate you whichever face I look at.'),
        ],
        no=[
            ("rec_misumi", "Bir yüzü değiştirmek kolay. O yüzle bıraktığın izi silmek başka iş. Ben yokum.", "Changing a face is easy. Erasing the trail you left with it is another matter. I'm out."),
            ("narrator", "Misumi omzunu yana düşürüp rafların arkasındaki aralıktan sıyrılıyor.", "Misumi drops one shoulder and slips through the gap behind the shelves."),
        ],
    ),
    "kimimaro": dict(
        start=[
            ("narrator", "Ses'ten gelen yolcular seni beyaz taşlı açıklığa yönlendiriyor. Kimimaro, taşların ortasında ayakta bekliyor.", "Travellers from the Sound direct you to a clearing of white stones. Kimimaro stands waiting among them."),
        ],
        meet=[
            ("rec_kimimaro", "Orochimaru-sama'nın adını anmadan Ses'ten birini aramazsın. Buyur, seni dinliyorum.", "You would not come looking for someone from the Sound without mentioning Lord Orochimaru. Go ahead. I am listening."),
            ("you", "Beş köye savaş açacağım. Yanımda dövüşmeni istiyorum.", "I will wage war on the five villages. I want you to fight beside me."),
            ("rec_kimimaro", "Öyleyse benimle düello et. Canım yarıya inince dur. Bir savaşçının gerektiğinde kılıcını indirebildiğini de görmek isterim.", "Then duel me. Stop when my health falls to half. I also want to see if a warrior can lower his blade when the time comes."),
        ],
        task=("Düelloda Kimimaro'nun canını yarıya indir.", "Reduce Kimimaro to half health in a duel."),
        done=[
            ("narrator", "Silahını indiriyorsun. Kimimaro avucundan çıkan kemiği geri çekiyor.", "You lower your weapon. Kimimaro withdraws the bone that emerged from his palm."),
            ("rec_kimimaro", "Yeter. Sözünü tuttun.", "Enough. You kept your word."),
        ],
        ask=[
            ("rec_kimimaro", "Bu bedeni Orochimaru-sama'ya adadım. Senin savaşınla onun buyruğu çatışırsa benden ne isteyeceksin?", "I have devoted this body to Lord Orochimaru. If his orders conflict with your war, what will you ask of me?"),
        ],
        right=[
            ("\"Onun buyruğu varsa bana söylersin. Beş köye karşı ortak bir hedef bulduğumuz sürece beraber dövüşürüz.\"", "\"If he gives you an order, tell me. We fight together as long as we share a target among the five villages.\""),
            ("\"Seni çağırmadan önce hangi görevi üstlenebileceğini sorarım. Orochimaru'ya verdiğin söz yüzünden çekilmen gerekirse planı ben değiştiririm.\"", "\"Before I call on you, I will ask what you can take on. If your promise to Orochimaru means you have to withdraw, I will change the plan myself.\""),
        ],
        wrong=(
            "\"Orochimaru ilk amacını verdi. Ben sana yenisini veririm. Bu savaşa katılırsan önceliğin benim buyruğum olur.\"",
            "\"Orochimaru gave you your first purpose. I will give you a new one. If you join this war, my orders come first.\"",
        ),
        yes=[
            ("rec_kimimaro", "Öyleyse seninle dövüşebilirim. Orochimaru-sama'ya verdiğim söz yerinde duruyor.", "Then I can fight beside you. My promise to Lord Orochimaru still stands."),
            ("whisper", "Bir sözü var diye kılıcını bile indiriyor, baba. Sen bir gün daha kalabilmek için sözünü çiğnedin. Seni o kapıda beklediğim için kendime kızıyorum.", "He'll even lower his blade for a promise, Dad. You broke yours so you could stay one more day. I hate that I waited for you at that door."),
        ],
        no=[
            ("rec_kimimaro", "Orochimaru-sama'nın buyruğunun yerini alabileceğini sandın. Yanıldın.", "You thought you could take the place of Lord Orochimaru's orders. You were mistaken."),
            ("narrator", "Kimimaro eğilip selam veriyor ve beyaz taşların arasından ayrılıyor.", "Kimimaro bows and walks away between the white stones."),
        ],
    ),
    "guren": dict(
        start=[
            ("narrator", "Yolcular dere kıyısında pembe kristaller görmüş. Guren'i söğütlerin altında, Kızıl Ova yoluna bakarken buluyorsun.", "Travellers saw pink crystals on the riverbank. You find Guren beneath the willows, looking towards the road to the Red Plain."),
        ],
        meet=[
            ("rec_guren", "Yukimaru'yu soracaksan yoluna git. Kabuto'dan o konuda yeterince söz duydum.", "If you're here to ask about Yukimaru, keep walking. I've heard enough from Kabuto on that subject."),
            ("you", "Seninle konuşmaya geldim. Beş köye karşı bir teşkilat kuruyorum.", "I came to speak to you. I am forming an organisation against the five villages."),
            ("rec_guren", "Önüme düş. Beni Kızıl Ova'ya götür. Yeni savaşını konuşmadan önce eskisinden ne kaldığını göreceğim.", "Lead the way. Take me to the Red Plain. I'll see what's left of the last war before we talk about your new one."),
        ],
        task=("Guren'e Kızıl Ova'ya kadar eşlik et.", "Escort Guren to the Red Plain."),
        done=[
            ("narrator", "Guren çökmüş siperin başında durup geldiğiniz yola dönüyor. Ovanın çıkışına uzun uzun bakıyor.", "Guren stops by a collapsed trench and looks back the way you came. She studies the way out of the plain."),
        ],
        ask=[
            ("rec_guren", "Kabuto, Yukimaru'nun içinde neyi uyandırabileceğine bakardı. Sen savaşı kaybetmeye başlarsan çocuktan ne isteyeceksin?", "Kabuto cared about what Yukimaru could awaken. If you start losing your war, what will you ask of the boy?"),
        ],
        right=[
            ("\"Yukimaru'dan tek isteğim tehlike varsa sana haber vermesi. Onu alıp gitmen gerekirse önünü açarım.\"", "\"The only thing I will ask of Yukimaru is to tell you if he is in danger. If you need to take him away, I will clear your path.\""),
            ("\"Buraya senin gücün için geldim. Yukimaru'ya cepheden uzakta kalacak bir yer ayırırız. Orada kalıp kalmayacağına ikiniz karar verirsiniz.\"", "\"I came for your strength. We will set aside a place for Yukimaru far from the front. The two of you decide whether he stays there.\""),
        ],
        wrong=(
            "\"Yukimaru'yu cepheden uzak tutarım. Başka çaremiz kalmazsa gücünü sen yanındayken kullanırız.\"",
            "\"I will keep Yukimaru away from the front. If we run out of options, we will use his power with you by his side.\"",
        ),
        yes=[
            ("rec_guren", "Peki. Seninle dövüşürüm. Yukimaru gitmek isterse yanında ben olurum.", "All right. I'll fight alongside you. If Yukimaru wants to leave, I'll be the one beside him."),
            ("whisper", 'Bir an annem konuşuyor sandım, baba. Beni de alıp giderdi. Sen onu bir çizik için o adamın önüne çağırdın. Senden nefret ediyorum.', 'For a moment I thought it was Mother speaking, Dad. She would have taken me away too. You called her in front of that man over a scratch. I hate you.'),
        ],
        no=[
            ("rec_guren", "Ben yanındayken çocuğu kullanabileceğini mi sandın? Git buradan.", "You thought I'd stand beside him while you used him? Get out of here."),
            ("narrator", "Guren ovadan çıkarken gözünü geldiğiniz yoldan ayırmıyor.", "As Guren leaves the plain, she keeps her eyes on the road you came by."),
        ],
    ),
    "gozu": dict(
        start=[
            ("narrator", "Söylenti seni bataklığın kıyısındaki yıkık menfeze götürüyor. Gozu, dar geçidin ağzında bekliyor.", "The rumour leads you to a ruined culvert at the edge of the marsh. Gozu stands at the mouth of the narrow passage."),
        ],
        meet=[
            ("rec_gozu", "Buradan geçme. Üç haydut ninja aşağıya indi.", "Don't go through here. Three rogue ninja went down there."),
            ("you", "Beş köye karşı savaşacak bir ekip kuruyorum. Guren'in ekibinde savaştığını duydum.", "I am putting together a force to fight the five villages. I heard you fought in Guren's squad."),
            ("rec_gozu", "Evet. Bu tarafta nöbeti ben tutuyorum. O üç haydudu yen. Geçit açık kalmalı.", "I did. I'm keeping watch on this side. Beat those three rogues. The passage needs to stay clear."),
        ],
        task=("3 haydut ninjayı yen.", "Defeat 3 rogue ninja."),
        done=[
            ("rec_gozu", "Yol açıldı. Birisi yaralı dönerse buradan çıkarabiliriz.", "The way is clear. If someone comes back hurt, we can get them out through here."),
        ],
        ask=[
            ("rec_gozu", "Guren yere düşerse onu sırtlarım. O sırada sen ilerleme emri verirsen ne olacak?", "If Guren goes down, I'll carry her out. What happens if you give the order to advance right then?"),
        ],
        right=[
            ("\"Guren'i alıp çıkarsın. Cepheyi tutmak için yanına başka birini veririm.\"", "\"You get Guren out. I'll send someone with you to hold the line.\""),
            ("\"Birini geride bırakmanın hesabını ben de biliyorum. Guren'e dönmen gerekirse haber ver. İlerlemeyi ben durdururum.\"", "\"I know the cost of leaving someone behind. If you have to go back for Guren, tell me. I'll halt the advance.\""),
        ],
        wrong=(
            "\"Önce mevziyi al. Guren dayanır. Yol açılınca dönüp onu çıkarırsın.\"",
            "\"Take the position first. Guren can hold out. Once the way is clear, go back and get her.\"",
        ),
        yes=[
            ("rec_gozu", "Tamam. Safına geçerim. Birini taşımak gerekirse beni çağır.", "All right. I'll join you. If someone needs carrying, call me."),
            ("whisper", "O, yaralısını sırtına alıyor, baba. Sen daha üçüncü gün eve dönmedin. Annemi de beni de orada bıraktın.", "He carries his wounded out, Dad. You couldn't even come home on the third day. You left Mother and me there."),
        ],
        no=[
            ("rec_gozu", "Guren'in dayanacağına güvenip onu orada bırakamam. Geçit bende kalır.", "I can't leave Guren there and count on her to hold out. I'll stay with the passage."),
            ("narrator", "Gozu menfezin girişine dönüp yüzünü bataklığa çeviriyor.", "Gozu returns to the culvert entrance and faces the marsh."),
        ],
    ),
    "rinji": dict(
        start=[
            ("narrator", "Bir arabacı seni terk edilmiş taş köprüye yönlendiriyor. Rinji'yi köprünün altındaki kuru sette buluyorsun.", "A cart driver directs you to an abandoned stone bridge. You find Rinji on the dry bank beneath it."),
        ],
        meet=[
            ("rec_rinji", "Buraya kadar geldiğine göre Guren'in ekibinde haberi kimin topladığını biliyorsun.", "If you came all this way, you know who gathered information for Guren's squad."),
            ("you", "Beş köye karşı işe yarayacak haber arıyorum. Yolları kimin tuttuğunu bilmem gerek.", "I want information I can use against the five villages. I need to know who holds the roads."),
            ("rec_rinji", "Raiga hasta çocuğu sırtında taşıyor. Ranmaru'nun neleri sezebildiğini bilmezsen yolda tek ninja var sanırsın.", "Raiga carries that sick boy on his back. If you don't know what Ranmaru can sense, you think there's only one ninja on the road."),
            ("rec_rinji", "Bana on iki demir külçe getir. Yol masrafını karşıla. Sonra sana hangi bilginin para ettiğini söylerim.", "Bring me twelve iron ingots. Cover my expenses. Then I'll tell you which information is worth paying for."),
        ],
        task=("Rinji'ye 12 demir külçe ver.", "Give Rinji 12 iron ingots."),
        done=[
            ("rec_rinji", "On iki. Şimdi elimde bir şey var. Senin elinde de olabilir.", "Twelve. Now I have something in hand. So could you."),
        ],
        ask=[
            ("rec_rinji", "Kabuto topladığım haberlerin değerini bilirdi. Seni savaşa sokacak kadar iyi bir haber getirirsem karşılığında ne alırım?", "Kabuto knew the value of what I found. If I bring you information good enough to move your war forward, what do I get for it?"),
        ],
        right=[
            ("\"Haberi doğrularız. İşe yararsa payını seferden önce alırsın. Beş köyün hazinesini beklemen gerekmez.\"", "\"We verify the information. If it holds up, you get your share before the campaign. You won't have to wait for the five villages' treasuries.\""),
            ("\"Haberin planı değiştirirse seni o planı kurduğumuz masaya çağırırım. Sonraki işi ve payını orada konuşuruz.\"", "\"If your information changes the plan, I'll give you a seat at the table when we make it. We can discuss your next job and your cut there.\""),
        ],
        wrong=(
            "\"Haberi düzenli ver. Savaş bitince kimin ne kadar işe yaradığını tek tek hesaplarım.\"",
            "\"Keep the reports coming. Once the war is over, I will work out what each person's contribution was worth.\"",
        ),
        yes=[
            ("rec_rinji", "Anlaştık. Bir dahaki sefere külçeleri sayarken sana bir isim veririm.", "Agreed. Next time I count the ingots, I'll give you a name."),
            ("whisper", 'Bir haberciye bir çizik yetti, baba. Annemin ne yapabildiğini ona bedavaya gösterdin. Bedelini biz ödedik.', 'One scratch was all a messenger needed, Dad. You showed him what Mother could do for free. We paid for it.'),
        ],
        no=[
            ("rec_rinji", "Savaş bitince hesabı kazanan tutar. Ben alacağımı o deftere yazdırmam.", "When the war is over, the winner keeps the books. I won't put what I'm owed in that ledger."),
            ("narrator", "Rinji köprü ayağının arkasından kıyı yoluna çıkıyor.", "Rinji steps around the bridge pier and takes the path along the bank."),
        ],
    ),
    "yukimaru": dict(
        start=[
            ("narrator", "Söylenti seni göl kıyısındaki barınağa götürüyor. Yukimaru, basamaklarda oturmuş suya bakıyor.", "The rumour leads you to a shelter by the lake. Yukimaru sits on the steps, looking at the water."),
        ],
        meet=[
            ("rec_yukimaru", "Guren'i gördün mü? Gelirse burada olacağımı söyledim.", "Have you seen Guren? I told her I'd be here if she came."),
            ("you", "Sana kalabileceğin bir yer göstermek istiyorum. Guren de gelebilir.", "I want to show you a place where you can stay. Guren can come too."),
            ("rec_yukimaru", "Bana on altı tatlı orman meyvesi getirir misin? Yarısını ona saklayacağım.", "Could you bring me sixteen sweet berries? I'll save half for her."),
        ],
        task=("Yukimaru'ya 16 tatlı orman meyvesi ver.", "Give Yukimaru 16 sweet berries."),
        done=[
            ("narrator", "Yukimaru meyveleri ikiye ayırıp yarısını bir beze sarıyor.", "Yukimaru divides the berries in two and wraps half in a cloth."),
            ("rec_yukimaru", "Bunlar Guren'in. Gelince veririm.", "These are Guren's. I'll give them to her when she comes."),
        ],
        ask=[
            ("rec_yukimaru", "Sen savaşa gittiğinde Guren beni nerede bulacak? Orası benim de dönebileceğim bir yer mi?", "When you go to war, where will Guren find me? Will it be somewhere I can come back to as well?"),
        ],
        right=[
            ("\"Guren'e yolu gösteririz. Orada sana bir yer ayırırım. Bir gün onun yanına gitmek istersen döndüğünde yerin durur.\"", "\"We will show Guren the way. I will set aside a place for you. If you go to be with her one day, your place will be there when you come back.\""),
            ("\"Ben gitmeden önce Guren'le birlikte kalacağınız yeri seçin. İkiniz de yolunu bilin. Oraya dönmek için benden izin alman gerekmez.\"", "\"Before I leave, choose where you want to stay with Guren. Make sure you both know the way. You can go back there without asking me.\""),
        ],
        wrong=(
            "\"Seni güvenli bir yere ben götürürüm. Guren'e yerini savaş bitince söyleriz. O zamana kadar beni beklersin.\"",
            "\"I'll take you somewhere safe. We'll tell Guren where you are after the war. Until then, you can wait for me.\"",
        ),
        yes=[
            ("rec_yukimaru", "Olur. Guren de yolu bilirse gelirim. Meyveleri yanıma alayım.", "All right. If Guren knows the way too, I'll come. Let me take the berries."),
            ("whisper", 'Üçüncü gece kapıya baktım, baba. Bir ara sesini duydum sandım. Keşke gelmiş olsaydın. Senden hâlâ nefret ediyorum.', 'I watched the door on the third night, Dad. For a moment I thought I heard your voice. I wish you had come home. I still hate you.'),
        ],
        no=[
            ("rec_yukimaru", "Burada kalırım. Guren beni burada arar.", "I'll stay here. This is where Guren will look for me."),
            ("narrator", "Yukimaru meyve bohçasını kucağına alıp göl yoluna bakıyor.", "Yukimaru takes the bundle of berries into his lap and watches the path by the lake."),
        ],
    ),
}

R2 = {**R2A, **R2B}
