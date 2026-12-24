"""Romance dialogue: konan (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Adımların yağmurun sesini bölmüyor. Çoğu kişi bu sessizlikte yürüyemez.', 'Your footsteps do not break the rain. Few people know how to walk so quietly.'),
        ("Ben Konan. Bana Amegakure'nin kâğıt meleği derler. Yüzünde savaşın gölgesi var ama bakışların duru.", "I am Konan, known as Amegakure's paper angel. You carry war's shadow, yet your gaze is clear."),
        ('Buralarda fırtına kolay dinmez, yabancı. Seni bu yağmura getiren ne?', 'Storms do not pass easily here, stranger. What brings you into this rain?'),
    ],
    'meet_c_warm': ('Sadece huzurlu bir sığınak arıyordum, Konan.', 'I was only looking for a quiet shelter, Konan.'),
    'meet_c_play': ('Belki de yağmurun altında bir melek bulacağımı hissettim.', "Maybe I had a feeling I'd find an angel in the rain."),
    'meet_c_cold': ('Yolum buraya düştü. Soruların için vaktim yok.', "My road led here. I don't have time for questions."),
    'meet_r_warm': ('Öyleyse saçak altına geç. Yağmurun altında kalanlara kapım kapalı değildir.', 'Then step under the eaves. My door is never shut to those caught in the rain.'),
    'meet_r_play': ('Melekler eskide kaldı... Ama sözün yağmuru bir anlığına unutturdu.', 'Angels belong to the past... Still, your words made me forget the rain for a moment.'),
    'meet_r_cold': ('Anlıyorum. Yolun açıksa yağmur seni oyalamasın.', 'I see. If your road is clear, do not let the rain keep you.'),
    'greet_met': ('Yine geldin, %name%. Yağmur dinmese de tanıdık bir yüz görmek iyi.', 'You came back, %name%. Even if the rain never stops, it is good to see a familiar face.'),
    'greet_dating': ('Gelişini kâğıtların hışırtısından bildim, %name%. Biraz yanımda kal.', 'I knew you were coming by the rustle of my paper, %name%. Stay beside me a while.'),
    'greet_married': ('Hoş geldin, %name%. Sen dönünce bu gri gökyüzü bile eve benzemeye başlıyor.', 'Welcome home, %name%. When you return, even this grey sky starts to feel like home.'),
    'greet_cold': ('Söyleyecek bir sözün yoksa gölgeni benden uzak tut.', 'If you have nothing real to say, keep your shadow away from me.'),
    'chat_a': [
        ('Çocukken Yahiko ve Nagato ile yağmurun hiç dinmediği bu sokaklarda barış düşlerdik.', 'As a child with Yahiko and Nagato, I dreamed of peace in these rain-soaked streets.'),
        ('O düşün ağırlığını hâlâ omuzlarımda taşırım. Bazen tek bir kâğıt çiçek bile teselli olur.', 'I still carry the weight of that dream. Sometimes even a single paper flower brings solace.'),
    ],
    'chat_b': [
        ('Kâğıt kırılgan görünür, oysa doğru katlandığında fırtınaya bile direnir.', 'Paper looks fragile, yet folded with care, it endures even a storm.'),
        ('İnsan kalbi de öyle sanırım. İzin verirsen her yaradan yeni bir şekil doğar.', 'A human heart is much the same, I think. Given time, every scar folds into new strength.'),
    ],
    'chat_c': [
        ("Amegakure'nin gözyaşları hiç bitmez derler ama peygamberçiçekleri yine de açar.", "They say Amegakure's tears never end, yet the cornflowers still bloom."),
        ('Eskiden dünyaya hep yukardan, kulelerden bakardım. Şimdi seninle yürümek daha gerçek.', 'I used to watch the world from high towers. Walking beside you feels far more real.'),
    ],
    'flirt_a': [
        ('Bana hep böyle sakin gözlerle mi bakarsın, %name%?', 'Do you always look at me with such steady eyes, %name%?'),
        ('Alışık değilim... Ama kalbim ilk kez yağmurdan değil, senden hızlanıyor.', 'I am not used to this... Yet for once, my heart races not from battle, but from you.'),
    ],
    'flirt_b': [
        ('Sözlerin kâğıt katlamak gibi; az ama yerli yerinde.', 'Your words are like folding paper—few, yet placed with care.'),
        ('Gülümsememi kolay kolay kimseye göstermem. Kıymetini bil.', 'I do not offer my smile lightly. Treasure it.'),
    ],
    'confess_you': ('Konan, gölgelerin içinde bile seninle nefes alıyorum. Benimle olur musun?', 'Konan, even among shadows, I breathe easier with you. Will you be mine?'),
    'confess': [
        ('Bir ömür başkalarının düşlerini bekledim, kendi kalbimi hiç dinlemedim.', "All my life I guarded others' dreams and never once listened to my own heart."),
        ('Ama senin yanında susmak bile huzur veriyor, %name%.', 'Yet even silence feels peaceful beside you, %name%.'),
        ('Evet. Bundan böyle bu yağmuru birlikte paylaşalım.', 'Yes. From now on, let us share this rain together.'),
    ],
    'propose_you': ('Konan, geçmişimiz ne kadar yaralı olursa olsun, kalan ömrümü seninle geçirmek istiyorum. Benimle evlenir misin?', 'Konan, however scarred our pasts may be, I want to spend the rest of my life with you. Will you marry me?'),
    'propose': [
        ('Elim titremesin diye yıllarca çabaladım... Şimdi yüzüğüne bakarken titriyor.', 'I spent years steady-handed through war... Yet looking at your ring, my fingers tremble.'),
        ('Yahiko ve Nagato da görseydi, sonunda gülümsediğim için sevinirlerdi, %name%.', 'If Yahiko and Nagato could see me now, they would be glad I found a reason to smile, %name%.'),
        ('Seninle evleneceğim. Kâğıt kanatlarım artık yalnız uçmayacak.', 'I will marry you. My paper wings will never fly alone again.'),
    ],
    'wedding': [
        ("Amegakure'nin eski taş köprüsünün altında, rüzgârın ıslatmadığı sessiz bir kovukta duruyorsunuz.", "You stand beneath Amegakure's old stone bridge, in a quiet shelter spared by the wind."),
        ('Suyun üstünde yüzlerce beyaz kâğıt çiçek süzülüyor; yağmur bile o an sesini kısıyor.', 'Hundreds of white paper blossoms drift across the water; even the rain softens its voice.'),
        ('Fırtına da gelse barış da, elim elinden ayrılmayacak, %name%. Yemin ederim.', 'Through storm or peace, my hand will never leave yours, %name%. That is my vow.'),
    ],
    'dark_stay': [
        ('Köylerin yandığını duydum... Açtığın savaşın külleri buraya kadar ulaştı.', 'I heard the villages are burning... The ashes of your war reached even here.'),
        ('Nagato da barışın ancak büyük bir acıyla doğacağına inanmıştı; bu karanlığı tanıyorum.', 'Nagato once believed peace could only be born of great pain; I know this darkness.'),
        ('Yine de seni terk etmeyeceğim, %name%. Sadece neden yürüdüğünü unutma, kalbini büsbütün kaybetme.', 'Even so, I will not abandon you, %name%. Just remember why you began, and do not lose your heart.'),
    ],
    'dark_reject': [
        ('Beş köyü ateşe verdin... Barış diye çıktığın yolun sonu buysa, benden sana yer yok.', 'You set the five villages ablaze... If this is where your road ends, there is no place for me.'),
        ("Yahiko'nun da Nagato'nun da uğruna öldüğü düşü küle çevirdin.", 'You turned the dream Yahiko and Nagato died for into ash.'),
        ('Benden bu kadar. Bir adım daha atarsan seni kendi ellerimle durdururum!', 'No more. Take one more step on this path, and I will stop you myself!'),
    ],
    'dark_c_kill': ('Onu hemen şimdi indir.', 'Strike her down now.'),
    'dark_c_leave': ('Bırak gitsin.', 'Let her go.'),
    'dark_kill': [
        ("Göz açıp kapayıncaya dek atılıyorsun; kılıcın Konan'ın karnından geçip gidiyor.", "You lunge in the blink of an eye, driving your blade straight through Konan's stomach."),
        ('Bir çığlık bile kopmuyor dudaklarından; kâğıt yapraklar gibi sessizce yere yığılıyor.', 'Not even a cry leaves her lips; she crumples to the ground as quietly as falling paper.'),
    ],
    'dark_kill_last': ('Demek... bu yağmurda da barış yokmuş...', 'So... there was no peace in this rain either...'),
    'dark_leave': [
        ('Bir daha karşıma çıkarsan acımam, %name%. Kâğıtlarım seni de savurur.', 'If we meet again, I will show no mercy, %name%. My paper will scatter you too.'),
        ('Konan yağmurun içine karışıp uzaklaşıyor; geride yalnızca ıslak bir sessizlik kalıyor.', 'Konan steps back into the rain and vanishes, leaving only wet silence behind.'),
    ],
    'gift_love': ('Tam da sevdiğim gibi. Böyle sade ve zarif bir şeyin kalbimde yeri ayrı.', 'Just what I love most. Something this simple and quiet holds a special place with me.'),
    'gift_like': ('Bunu benim için mi düşündün? İnceliğin için teşekkür ederim.', 'Did you think of me when you brought this? Thank you for your kindness.'),
    'gift_neutral': ('Teşekkürler. Küçük şeylerin de kıymeti vardır.', 'Thank you. Even small offerings have their worth.'),
    'gift_dislike': ('Bunu yanımda tutamam. Lütfen geri al.', 'I cannot keep something like this. Please take it back.'),
    'gift_bouquet': ('Sekiz farklı çiçek... Bütün bu renkleri bir araya toplaman içimi ısıttı.', 'Eight different blossoms... Gathering all these colours together truly warmed my heart.'),
    'gift_wait': ('Bugünlük armağanın bana yeter, %name%. Yarın yine gelirsin.', "Today's gift is already enough for me, %name%. Come see me again tomorrow."),
    'follow': ('Önden yürü. Kanatlarım seninle birlikte süzülecek.', 'Lead the way. My wings will glide beside you.'),
    'stay': ('Burada bekleyeceğim. Döndüğünde beni aynı yerde bulursun.', 'I will wait right here. You will find me when you return.'),
    'hurt': ('Bana el mi kaldırdın? Sabrımı sınama!', 'You raised a hand against me? Do not test my patience!'),
    'q1_ask': [
        ("Amegakure'de yağmur hiç dinmezdi. Çocukken çatılara vuran sesiyle uyurduk.", 'In Amegakure, the rain never stopped. As children, we fell asleep to the sound of it on the roofs.'),
        ('Burada yağmur başladığında yanıma gel, %name%. Seninle o zaman konuşmak istiyorum.', 'Come talk to me when it starts raining here, %name%. There is something I want to tell you then.'),
    ],
    'q1_done': [
        ("Dinle. Yahiko'yla Nagato yanımdayken evin sesi buydu.", 'Listen. When Yahiko and Nagato were beside me, this was the sound of home.'),
        ('Onlar gittikten sonra da yağmur aynı sesle yağdı. En çok buna alışmak zor geldi.', 'The rain sounded just the same after they were gone. That was the hardest thing to get used to.'),
        ('Geldin ya, %name%... Şimdi biraz daha dinleyebilirim. Yanıma otur.', 'You came, %name%... I think I can listen a little longer now. Sit with me.'),
    ],
    'q2_ask': [
        ("Yahiko'yla Nagato'yu anmak için mezarlarına kâğıttan çiçekler bırakacağım. Onları hep kendi ellerimle katlarım.", "I leave paper flowers at Yahiko and Nagato's graves to remember them. I always fold the flowers myself."),
        ('Bana 16 yaprak kâğıt getirir misin, %name%? Bu sefer çiçekleri katlarken yanımda olmanı isterim.', 'Will you bring me 16 sheets of paper, %name%? This time, I would like you beside me while I fold them.'),
    ],
    'q2_done': [
        ('On altısı da burada. Bak, ilk katı tırnağınla bastırırsan çiçek açıldığında yaprakları dağılmaz.', 'All sixteen are here. See? Press the first crease with your fingernail and the petals will hold when the flower opens.'),
        ("Amegakure'de bana melek derlerdi. Yahiko'yla Nagato'nun yanında sadece Konan'dım.", 'In Amegakure, they called me an angel. With Yahiko and Nagato, I was just Konan.'),
        ('Şu ilk çiçeği beraber katlayalım, %name%. Seni tanısalardı sevinirlerdi.', 'Let us fold this first flower together, %name%. They would have been glad to know you.'),
    ],
    'q3_ask': [
        ("Dört adam. Nagato'nun gözlerini almak için mezarını açmaya gelmişler. İşte buradalar.", "Four men. They have come to dig up Nagato's grave for his eyes. They are here."),
        ('Mezara giden yolu kâğıtlarımla kapatacağım. Yanımda dur, %name%. Dördünü de durdurmalıyız.', 'I will block their way to the grave with my paper. Stay with me, %name%. We have to stop all four.'),
    ],
    'q3_done': [
        ('Mezara dokunamadılar. Şu çiçeğin bir yaprağı ezilmiş... Dur, düzelteyim.', 'They never touched the grave. One of the petals is crushed... Wait. Let me straighten it.'),
        ('Buraya her gelişimde onlara eskiden konuştuklarımızı anlatırdım. Bugün ilk kez yarından söz etmek istiyorum.', 'Every time I came here, I would tell them about the things we used to talk about. Today I want to tell them about tomorrow.'),
        ("Yahiko'nun barış düşü, Nagato'nun da... Belki artık benim de. Yarın yine yanımda ol, %name%.", "Yahiko's dream of peace, Nagato's... and now maybe mine, too. Come back tomorrow, %name%. I want you beside me."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Evin Sesi', 'The Sound of Home'),
    'j1_story': ("Yağmur Konan'a hem Amegakure'deki evini hem de kaybettiği dostlarını hatırlatıyor. Bu kez yağmuru %name% ile dinlemek istiyor.", 'Rain reminds Konan of her home in Amegakure and the friends she lost. This time, she wants to listen with %name%.'),
    'j1_goal': ('Yağmur yağarken Konan ile konuş.', 'Talk to Konan while it rains.'),
    'j2_title': ('Anma Çiçekleri', 'Flowers of Remembrance'),
    'j2_story': ("Konan, Yahiko ile Nagato'nun anısına kâğıttan çiçekler katlamak istiyor. İlk çiçeği bu kez %name% ile katlayacak.", 'Konan wants to fold paper flowers in memory of Yahiko and Nagato. This time, she will fold the first flower with %name%.'),
    'j2_goal': ("Konan'a 16 yaprak kâğıt getir.", 'Bring Konan 16 sheets of paper.'),
    'j3_title': ('Mezar Başında', 'At the Graveside'),
    'j3_story': ("Dört adam Nagato'nun gözlerini almak için mezarını açmaya geliyor. Konan, mezarı korumak için %name% ile omuz omuza savaşıyor.", "Four men come to dig up Nagato's grave for his eyes. Konan fights beside %name% to protect it."),
    'j3_goal': ("Konan'la birlikte saldıran 4 adamı yen.", 'Defeat all 4 attackers alongside Konan.'),
}
NEW = {
    'jealous': [
        ('Bir başkasıyla flört ettiğini gördüm, %name%. Bir de senden duymak isterim.', 'I saw you flirted with someone else, %name%. I want to hear it from you, too.'),
        ('Yanında susmak bile içimi rahatlatırdı... Şimdi susman canımı yakıyor.', 'Even silence beside you used to put me at ease... Now your silence hurts.'),
        ('Söyle, %name%. Hâlâ benimle olmak istiyor musun?', 'Tell me, %name%. Do you still want to be with me?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Konan. Seni incittim, bunu telafi etmek istiyorum.', 'I am sorry, Konan. I hurt you, and I want to make it right.'),
    'jealous_c_end': ('Konan, ayrılmamız daha iyi olur.', 'Konan, it would be best if we parted.'),
    'forgive': [
        ('Seni affediyorum, %name%. İçimdeki sızı hemen geçmez, biliyorum.', 'I forgive you, %name%. I know the hurt will take time to fade.'),
        ('Yarın köprünün oraya gel. Söylediklerinde samimi olduğunu göster bana.', 'Come to the bridge tomorrow. Show me you meant what you said.'),
    ],
    'leave': [
        ('Çok incindim, %name%. Bu kez seni affedemem.', 'I am deeply hurt, %name%. This time, I cannot forgive you.'),
        ('Burada bitirelim. Bir süre yağmuru tek başıma dinlemek istiyorum.', 'Let us end it here. I want to listen to the rain alone for a while.'),
    ],
    'repair_done': [
        ('Geldin, %name%. Sözünü tutman içimi rahatlattı.', 'You came, %name%. It puts me at ease to know you kept your word.'),
        ('Gel, yanıma otur. Bu yağmuru yine birlikte dinleyelim.', 'Come sit beside me. Let us listen to the rain together again.'),
    ],
    'breakup_you': ('Konan, artık seninle birlikte olmak istemiyorum. Ayrılmak istiyorum.', 'Konan, I do not want to be with you anymore. I want us to part.'),
    'breakup': [
        ('Öyleyse seni tutmayacağım, %name%. Biraz burada kalacağım.', 'Then I will let you go, %name%. I will stay here a little longer.'),
        ('Bir gün bu köprüden geçerken beni hatırlarsan... Umarım güzel bir anımız gelir aklına.', 'If you think of me when you cross this bridge one day... I hope you remember a good moment we shared.'),
    ],
    'rival': [
        ('Seni sevgilinle gördüm, %name%. Bana öyle bakarken bunu da söyleyebilirdin.', 'I saw you with your girlfriend, %name%. You could have told me when you looked at me like that.'),
        ('Bir an sana inanmıştım... Şimdi biraz uzak dur benden.', 'For a moment, I believed you... Keep your distance from me now.'),
    ],
    'open_you': ('Konan, birlikte kalıp başka insanlarla da görüşmemize ne dersin?', 'Konan, how would you feel about staying together and seeing other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Ben bu yolu yalnız seninle yürümek istiyorum.', 'No, %name%. I want to walk this road with you alone.'),
        ('Sen başka türlü istiyorsan, yollarımız burada ayrılır.', 'If you want something different, our paths part here.'),
    ],
    'gossip': ('Sevgilinin arkasından bir başkasıyla flört ettiğini gördüm, %name%. Senden bunu beklemezdim.', "I saw you flirted with someone behind your girlfriend's back, %name%. I did not expect that from you."),
    'after': [
        ('Döndüğünden beri gözlerin yağmurun ötesine dalıyor, %name%. Seni böyle susturan ne?', 'Ever since you returned, your eyes have been fixed somewhere beyond the rain, %name%. What has made you so quiet?'),
        ('Bu sessizlik canımı yakıyor... Hâlâ yanımda kalmak istiyor musun?', 'This silence hurts... Do you still want to stay beside me?'),
    ],
    'after_stay': [
        ('Öyleyse kal, %name%. Ben de seni yanımda istiyorum.', 'Then stay, %name%. I want you here with me too.'),
        ('Söylemediğin bir şey var, gözlerinden belli. Gel, yağmuru birlikte dinleyelim.', 'I can see in your eyes that there is something you have left unsaid. Come, let us listen to the rain together.'),
    ],
}
