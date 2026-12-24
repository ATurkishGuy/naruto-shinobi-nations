"""Romance dialogue: karin (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Dur bakalım. Gözlüğümü düzeltmeme bile fırsat vermeden yaklaştın; çakran daha kapıdan bağırıyor.', 'Hold on. You walked up before I could even adjust my glasses; your chakra was practically shouting from the door.'),
        ('Ben Karin Uzumaki. Eski Ses laboratuvarlarını bilirim, insanların içini de çakrasından okurum.', "I'm Karin Uzumaki. I know the old Sound labs, and I read people's insides straight from their chakra."),
        ('Senin çakran karmakarışık ama yalan söylemiyor. Hım... yine de burnumun dibine girme hemen.', "Your chakra is a mess, though it doesn't lie. Hmph... don't crowd me right away anyway."),
    ],
    'meet_c_warm': ('Sadece selam vermek istedim. Yüzün yorgun görünüyor.', 'I just wanted to say hello. You look tired.'),
    'meet_c_play': ('Çakramı bu kadar beğendiysen bir daha uğrarım o zaman.', "If you're that fond of my chakra, I'll come by again."),
    'meet_c_cold': ('İnsanları izinsiz okumayı bırak. İşim var.', "Stop reading people without asking. I'm busy."),
    'meet_r_warm': ('Y-yorgun değilim! Sadece sabaha kadar sensör nöbetindeydim. ...Sağ ol yine de.', "I-I'm not tired! I was just on sensor watch till dawn. ...Thanks anyway."),
    'meet_r_play': ('Saçmalama, beğendiğim falan yok! Sadece ölçümü düzgün almam gerekti, o kadar.', "Don't be ridiculous, I don't like it! I just needed a clean reading, that's all."),
    'meet_r_cold': ('Peh, sen bilirsin. Sanki ben senin gürültülü çakranı dinlemeye çok meraklıydım.', 'Tch, suit yourself. Like I was dying to listen to your noisy chakra anyway.'),
    'greet_met': ('Yine mi sen? Bari gizlice yaklaşmaya çalışma, çakran hemen ele veriyor seni.', "You again? At least don't sneak up; your chakra gives you away immediately."),
    'greet_dating': ('Ah, %name%... Yani, tam da seni düşünmüyordum! Sadece çakran yaklaştı sandım.', "Oh, %name%... I mean, it's not like I was thinking of you! I just felt your chakra nearby."),
    'greet_married': ('Hoş geldin, %name%. Çakran hâlâ biraz dağınık ama artık benim yanımda duruluyor, değil mi?', "Welcome back, %name%. Your chakra's still a bit ragged, yet it settles down beside me, doesn't it?"),
    'greet_cold': ('Uzak dur. Çakranın kokusunu bile duymak istemiyorum.', "Stay back. I don't even want to catch a trace of your chakra."),
    'chat_a': [
        ('Ses sığınaklarında yıllarca tek başıma nöbet tuttum. Çakra okumayı o karanlıkta öğrendim.', 'I kept watch alone in the Sound hideouts for years. I learned to read chakra in that dark.'),
        ('O yüzden bana yalan söylemeye kalkma. Yüzün değişse de kalbinin ritmi hemen ele verir.', "So don't bother lying to me. Even if your face changes, your heartbeat gives you right away."),
    ],
    'chat_b': [
        ('Gözlüğümü neden mi silip duruyorum? Senin gibi dağınık tiplere net bakabilmek için!', 'Why do I keep wiping my glasses? So I can get a clear look at messy types like you!'),
        ('Eskiden beni sadece yara iyileştirmek için kullanırlardı. Sen ilk kez hâlimi sordun; tuhaf geldi.', 'People used to keep me around only to heal their wounds. You actually asked how I was; felt weird.'),
    ],
    'chat_c': [
        ('Acı yemekleri severim, baharatı bol olacak. Senin gibi tatsız tuzsuz duranlara iyi gelir aslında.', "I like spicy food, the hotter the better. Honestly, it'd do bland guys like you some good."),
        ('Kızıl Yosun kokusu da kafamı toplar. Laboratuvardan kalan tek iyi alışkanlığım o.', "The scent of Red Moss clears my head too. It's the one decent habit I kept from the lab."),
    ],
    'flirt_a': [
        ('N-ne diyorsun sen durup dururken?! Gözlüğüm buharlandı senin yüzünden!', "W-what are you saying out of nowhere?! You're making my glasses fog up!"),
        ('...Ama çakran gerçekten hızlandı. Dalga geçmiyorsan... fena değilmiş.', "...Though your chakra really sped up. If you're not joking... it wasn't bad."),
    ],
    'flirt_b': [
        ('Hım! Böyle boş laflara kanacağımı mı sandın? Ben duygu okurum, unuttun mu?', 'Hmph! Did you think sweet talk works on me? I read feelings, remember?'),
        ('Yalnız... kalbinin gerçekten ısındığını hissetmesem çoktan tekmelemiştim seni.', "Just... if I didn't feel your heart genuinely warming up, I'd have kicked you already."),
    ],
    'confess_you': ('Çakramı benden iyi okuyorsun, Karin. Benimle olmanı istiyorum; sadece yanımda kal.', 'You read my chakra better than I do, Karin. I want you with me; just stay by my side.'),
    'confess': [
        ('S-sen ciddi misin?! Kalbin öyle bir çarpıyor ki başım döndü!', "A-are you serious?! Your heart is pounding so hard it's making my head spin!"),
        ('Kimse beni sadece ben olduğum için istememişti... Hep bir işe yaradığım kadar vardım.', 'Nobody ever wanted me just for who I am... I only ever mattered while I was useful.'),
        ('Tamam, %name%! Kabul ediyorum. Ama bana bir kez bile yalan söylersen fena bozuşuruz!', "Fine, %name%! I accept. Just know we're done if you lie to me even once!"),
    ],
    'propose_you': ('Yüzüm de geçmişim de eksik, Karin. Ama seninle gerçek bir yuva kurmak istiyorum. Benimle evlenir misin?', 'My face and my past are both incomplete, Karin. Yet I want a real home with you. Will you marry me?'),
    'propose': [
        ('B-bu yüzük... Dalga geçmiyorsun, değil mi? Çakran hiç bu kadar sakin ve net olmamıştı!', "T-this ring... You're not messing with me, right? Your chakra has never been this steady and clear!"),
        ('Uzumaki kanı yüzünden hep kaçtım, hep saklandım. Senin yanında ilk kez saklanmam gerekmiyor.', "Because of my Uzumaki blood I always ran and hid. Beside you, I don't have to hide anymore."),
        ('Evet, %name%! Elbette evlenirim. Yüzüğümü tak da vazgeçmiş gibi görünme!', "Yes, %name%! Of course I'll marry you. Put it on before you look like you're chickening out!"),
    ],
    'wedding': [
        ('Eski taş sunağın etrafına kırmızı fenerler asılmış; rüzgârda hafifçe sallanıyorlar.', 'Red lanterns hang around the old stone shrine, swaying gently in the evening breeze.'),
        ('Karin gözlüğünün kenarını düzeltip derin bir nefes alıyor; yüzündeki kızarıklık fenerlerden değil.', "Karin adjusts the rim of her glasses and takes a deep breath; the flush on her cheeks isn't from the lanterns."),
        ('Senin çakranı ömrüm boyunca okuyacağım, %name%. Karanlıkta da kalsan ışığı ben tutarım.', "I'll read your chakra for as long as I live, %name%. Even in the dark, I'll hold the light."),
    ],
    'dark_stay': [
        ('Köylerin yandığını duydum. Çakrandaki o karanlığı baştan beri görüyordum zaten...', 'I heard the villages are burning. I saw that darkness in your chakra from the start...'),
        ('Aptal! Dünya umurumda değil sanma, içim parçalanıyor. Ama sana yalan söylemeyen tek kişi benim.', "Idiot! Don't think I don't care, it tears me up inside. Yet I'm the only one who won't lie to you."),
        ('Eğer bu ateşe yürüyorsan yanında kalacağım, %name%. Beni de yakacaksan en azından gözümün içine bak.', "If you're walking into that fire, I'm staying beside you, %name%. If you burn me too, at least look me in the eye."),
    ],
    'dark_reject': [
        ('Yeter! Köyleri yakarken benden gerçeği saklayabileceğini mi sandın? Çakran kan kokuyor!', 'Enough! Did you think you could hide it from me while burning villages? Your chakra reeks of blood!'),
        ('Beni de ötekiler gibi kör bir araç mı sandın?! Yalanların midemi bulandırıyor!', 'Did you think I was a blind tool like the rest?! Your lies make me sick!'),
        ('Burada bitti. Bir adım daha atarsan seni ilk ben durdururum, arkana bile bakma!', "We're done here. Take one more step and I'll stop you myself—don't even look back!"),
    ],
    'dark_c_kill': ('Kılıcını çek; konuşmasına izin verme.', "Draw your blade; don't let her speak."),
    'dark_c_leave': ('Elini indir; gitmesine izin ver.', 'Lower your hand; let her go.'),
    'dark_kill': [
        ('Göz açıp kapayıncaya kadar atılıyorsun; çeliğin karnından geçerken gözlüğü taşlara düşüyor.', 'You lunge in the blink of an eye; as your blade pierces her stomach, her glasses clatter onto the stone.'),
        ('Karin nefesini tutarak dizlerinin üstüne çöküyor, sonra sessizce yere yığılıyor.', 'Karin catches her breath, drops to her knees, and falls quietly to the ground.'),
    ],
    'dark_kill_last': ('...Hissetmiştim... ama yine de... inanmak istedim...', '...I felt it... and yet... I still wanted to believe...'),
    'dark_leave': [
        ('Beni bıraktığına pişman olacaksın. Bir gün o çakranı kendi elimle söndüreceğim.', "You'll regret letting me walk away. One day I'll snuff out that chakra with my own hands."),
        ('Karin gözlüğünü sıkıca tutup karanlığın içine karışıyor; çakrası da iz bırakmadan siliniyor.', 'Karin grips her glasses and slips into the dark; her chakra vanishes without a trace.'),
    ],
    'gift_love': ('B-bunu benim için mi getirdin?! Tam da en sevdiğim şey... Sırıtma öyle, teşekkür ederim!', "Y-you brought this for me?! It's my absolute favorite... Stop grinning like that, thank you!"),
    'gift_like': ('Hım, fena sayılmaz. Zevksiz biri olmadığını biliyordum zaten.', "Hmph, not bad at all. I knew you weren't completely tasteless."),
    'gift_neutral': ('Bana mı? Eh, lazım olur belki. Sağ ol.', 'For me? Well, might come in handy. Thanks.'),
    'gift_dislike': ('Dalga mı geçiyorsun?! Bu çöpü hemen gözümün önünden kaldır!', 'Are you kidding me?! Get this garbage out of my sight right now!'),
    'gift_bouquet': ('Sekiz çiçek... Bunları tek tek mi topladın? Kalbin de ellerin gibi titriyor, aptal...', "Eight flowers... Did you pick all of these yourself? Your heart's shaking as bad as your hands, dummy..."),
    'gift_wait': ('Bugün zaten bir şey verdin ya! Şımartmaya mı çalışıyorsun beni? Yarın gel.', 'You already gave me something today! Trying to spoil me or what? Come back tomorrow.'),
    'follow': ('İyi, peşinden geliyorum. Ama hislerimi dinlemezsen kulağını çekerim!', "Fine, I'm coming with you. Ignore what I sense and I'll pull your ear!"),
    'stay': ('Tamam, burada bekliyorum. Çok geç kalırsan çakranı ta buradan takip ederim, ona göre.', "Alright, I'll wait here. Take too long and I'll track your chakra from here, got it?"),
    'hurt': ('Aklını mı kaçırdın?! Bana mı vuruyorsun, çek elini üstümden!', 'Have you lost your mind?! Are you hitting me—get your hands off me!'),
    'q1_ask': [
        ('Bana 4 tane Kızıl Yosun getir, %name%. Çakra nöbetinden sonra şakaklarım zonkluyor. Merhem yapacağım.', 'Bring me 4 pieces of Red Moss, %name%. My temples are pounding after sensor duty. I need to make a salve.'),
        ('Mağara taşlarına bak. Senin avucun da çizilmiş. Elini saklayınca çakranı da gizledin mi sandın?', 'Look on the cave walls. And your palm is scraped up. Did you think hiding your hand would hide your chakra too?'),
    ],
    'q1_done': [
        ('Hım, dördü de taze. Al, merhemden sana da ayırdım. Avucunu aç da süreyim.', 'Hmph, all four are fresh. Here, I saved some salve for you. Open your hand and let me put it on.'),
        ('Eskiden yaralarını iyileştirmek için kolumu ısırırlardı. Bir kere bile izin istemediler. Hâlâ aklıma geldikçe dişlerimi sıkıyorum.', 'They used to bite my arm to heal their wounds. They never asked once. I still grit my teeth thinking about it.'),
        ('B-bir de merhemi önce kendi şakağıma sürmemi bekledin ya... Sağ ol. Elini de çekme hemen, daha bitirmedim.', "Y-you even waited for me to put some on my temples first... Thanks. Hold still a little longer. I'm almost done."),
    ],
    'q2_ask': [
        ("%name%, benimle Orochimaru'nun eski Ses sığınağının arkasındaki bataklığa gel. Sana sazlığın içinde bir yer göstereceğim.", "Come with me to the swamp behind Orochimaru's old Sound hideout, %name%. There's a spot in the reeds I want to show you."),
        ('Üç çatallı söğüde kadar peşimden gel. Su bulanırsa koluma tutun. Gözlüğümü düşürürsen bu sefer seni ben ısırırım!', "Follow me to the willow with three forks. If the water clouds up, grab my arm. Knock my glasses off and I'll bite you this time!"),
    ],
    'q2_done': [
        ('Şu köke otur. Orochimaru beni nöbete diktiğinde buraya kaçardım. Gözlüğümü çıkarıp biraz kurbağaları dinlerdim.', "Sit on that root. When Orochimaru put me on watch, I'd slip out here, take off my glasses and listen to the frogs for a while."),
        ('Yolu ilk seferde tuttun, fark ettin mi? Yarın hatırlamak isteyeceğin bir yer daha var artık.', "You remembered the way on your first try. Did you notice? Now you've got another place you might want to remember tomorrow."),
        ('G-gözlüğümü tutsana. Biraz daha oturalım. Kurbağaları dinlerken senin çakranı da duymak hoşuma gitti.', "H-hold my glasses for me. Let's sit a little longer. I like feeling your chakra while I listen to the frogs."),
    ],
    'q3_ask': [
        ('Dur, %name%! Dört çakra hissediyorum. Biri eski Ses nöbetçilerinden. Yaralıyken kolumu zorla tutan oydu.', "Hold it, %name%! I sense four chakra signatures. One's an old Sound guard. He held my arm down when he was wounded."),
        ('Yine beni almaya gelmişler. Dördünü de durduracağız. Uzumaki zincirlerimi görünce yüzlerini görmek istiyorum!', "They've come to take me again. We're stopping all four. I want to see their faces when my Uzumaki chains come out!"),
    ],
    'q3_done': [
        ('Dördünün de çakrası duruldu. Hım, nöbetçi zincirlerimi görünce elini ne çabuk çekti ama!', 'All four chakra signatures have gone quiet. Hmph, that guard sure pulled his hand back fast when he saw my chains!'),
        ('Kavga bittiğinde elime uzandın, sonra bekledin. ...Ver elini şimdi. Parmaklarım hâlâ titriyor.', 'When it was over, you reached for my hand, then waited. ...Give me your hand now. My fingers are still shaking.'),
        ('S-sıkı tut, aptal. Bataklığa bir daha gidelim mi, %name%? Bu sefer elimi yolda da tutarsın.', 'H-hold it tight, idiot. Can we go back to the swamp sometime, %name%? You can hold my hand on the way there, too.'),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Kızıl Merhem', 'Crimson Salve'),
    'j1_story': ('Çakra nöbeti Karin\'in başını ağrıtıyor. Merhem hazırlamak için taze Kızıl Yosun arıyor.', 'Sensor duty has left Karin with a headache. She needs fresh Red Moss to make a salve.'),
    'j1_goal': ('Mağara taşlarından 4 Kızıl Yosun topla ve Karin\'e götür.', 'Gather 4 pieces of Red Moss from cave walls and bring them to Karin.'),
    'j2_title': ('Sazların Arasında', 'Among the Reeds'),
    'j2_story': ('Karin, eski Ses sığınağında nöbet tuttuğu günlerden kalma gizli bir yeri %name% ile paylaşmak istiyor.', 'Karin wants to show %name% a quiet spot she kept secret back when she stood watch at the Sound hideout.'),
    'j2_goal': ("Karin'le bir bataklığa git ve orada onunla konuş.", 'Take Karin to a swamp and talk to her there.'),
    'j3_title': ('Uzumaki Zincirleri', 'Uzumaki Chains'),
    'j3_story': ('Dört avcı, iyileştirme gücü için Karin\'i ele geçirmeye geliyor. Karin onları %name% ile birlikte karşılamaya kararlı.', "Four hunters are coming to seize Karin for her healing power. She's determined to face them with %name% at her side."),
    'j3_goal': ('Karin\'le birlikte dört avcıyı alt et.', 'Defeat all four hunters alongside Karin.'),
}
NEW = {
    'jealous': [
        ('Dur bakalım, %name%. Başka birine asıldığını gördüm... Görmedim mi sandın?', 'Hold it, %name%. I saw you hit on someone else... Thought I would not notice?'),
        ('Gözümün içine bak da söyle! Çakran şimdiden karmakarışık.', "Look me in the eye and tell me! Your chakra's already a mess."),
        ('Sana güvenmiştim, aptal... Bunu niye başkasından duymak zorunda kaldım?', 'I trusted you, idiot... Why did I have to hear it from someone else?'),
    ],
    'jealous_c_sorry': ('Haklısın, Karin. Özür dilerim, bir daha yapmayacağım.', "You're right, Karin. I'm sorry, and I won't do it again."),
    'jealous_c_end': ('Seni kırdım, Karin. Bence ayrılmalıyız.', 'I hurt you, Karin. I think we should break up.'),
    'forgive': [
        ('Hım... Özrünü kabul ediyorum, %name%. Ama hâlâ canım yanıyor.', 'Hmph... I accept your apology, %name%. It still hurts, though.'),
        ('Yarın gel. Bu sefer sözünde dur da ciddi olduğunu göreyim.', 'Come back tomorrow. Keep your word this time so I can see you mean it.'),
    ],
    'leave': [
        ('Yeter, %name%. Affetmek istedim ama içim elvermiyor.', "Enough, %name%. I wanted to forgive you, but I can't bring myself to."),
        ('Burada bitti. Biraz yalnız kalmak istiyorum... Git artık.', "We're done here. I want to be alone for a bit... Just go."),
    ],
    'repair_done': [
        ('Geldin, %name%... Hım, bu sefer sözünde durdun.', 'You came, %name%... Hmph, you kept your word this time.'),
        ('Gel yanıma, aptal... Barıştık işte. Özledim seni.', "Come sit by me, idiot... We're good now. I missed you."),
    ],
    'breakup_you': ('Karin... Ben ayrılmak istiyorum.', 'Karin... I want to break up.'),
    'breakup': [
        ('B-bir daha söyleme! Çakrandan anladım zaten... Ciddisin.', "D-don't say it again! I can tell from your chakra... You mean it."),
        ('Tamam, %name%. Git de gözlüğümü sileyim.', 'Fine, %name%. Go on, let me wipe my glasses.'),
    ],
    'rival': [
        ('Sevgilin varmış, %name%. Bana o lafları ederken bunu söylemek hiç aklına gelmedi mi?', 'So you have a girlfriend, %name%. Did it never occur to you to tell me while you were sweet-talking me?'),
        ('Hım... Bir an hoşuna gittiğimi sandım. Bir daha bana öyle konuşma.', "Hmph... For a second I thought you liked me. Don't talk to me like that again."),
    ],
    'open_you': ('Karin, birlikte kalıp başkalarıyla da görüşsek olur mu?', 'Karin, could we stay together and see other people too?'),
    'open_refuse': [
        ('Olmaz, %name%. Ben seninle baş başa bir ilişki istiyorum.', 'No, %name%. I want it to be just the two of us.'),
        ('Sen başka türlü istiyorsan burada bitirelim. Sonra ikimizin de canı daha çok yanar.', "If you want something different, let's end it here. It'll hurt both of us more later."),
    ],
    'gossip': ('Peh, %name%... Sevgilinin arkasından başkasına asıldığını gördüm. Senden bunu beklemezdim.', "Tch, %name%... I saw you hit on someone behind your girlfriend's back. I didn't expect that from you."),
    'after': [
        ('%name%, bir bak bana! Döndüğünden beri çakran darmadağın, gözlerin de dalıp duruyor... ne oldu sana?', "%name%, look at me! Your chakra's been all over the place since you got back, and you keep staring into space... what happened to you?"),
        ('B-bunu sormak hiç hoşuma gitmiyor ama... hâlâ benimle olmak istiyor musun?', 'I-I hate having to ask this, but... do you still want to be with me?'),
    ],
    'after_stay': [
        ('Hım... Çakran o sözü söylerken duruldu, %name%. Ben de kalmanı istiyorum, tamam mı?', 'Hmph... Your chakra settled when you said that, %name%. I want you to stay too, okay?'),
        ('Bir şey sakladığın hâlâ belli... Gel buraya, aptal, sarıl bana.', "I can still tell you're hiding something... Come here, idiot, give me a hug."),
    ],
}
