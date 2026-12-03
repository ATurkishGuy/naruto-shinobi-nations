"""Romance dialogue: hinata (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Ş-şey... Merhaba. Adımlarınız çok sessizdi, neredeyse fark edemiyordum.', "U-um... Hello. Your footsteps were so quiet, I almost didn't notice you."),
        ("Ben Konoha'dan Hinata Hyuga. Buralarda pek yabancı görmeyiz.", "I'm Hinata Hyuga of the Leaf. We don't see many strangers around here."),
        ('Yüzünüzde eski savaşların yorgunluğu var... Umarım iyisinizdir.', "You carry the weariness of old battles... I hope you're doing alright."),
    ],
    'meet_c_warm': ('İyiyim, sorduğun için teşekkürler. Adım %name%.', "I'm alright, thanks for asking. I'm %name%."),
    'meet_c_play': ('Beni fark eden ilk kişi sensin. Adım %name%, bu gözler tehlikeli.', "You're the first to spot me. I'm %name%, and those eyes are dangerous."),
    'meet_c_cold': ('Ben %name%. Yolumda durma, yeter.', "I'm %name%. Just stay out of my way."),
    'meet_r_warm': ('Tanıştığımıza sevindim, %name%. Sesiniz... insanın içini rahatlatıyor.', 'Nice to meet you, %name%. Your voice... it puts me at ease.'),
    'meet_r_play': ('T-tehlikeli mi? Ş-şey, Byakugan sadece alışkanlık! Yüzüm kızarmadı, değil mi?', "D-dangerous? U-um, the Byakugan is just habit! I'm not blushing, am I?"),
    'meet_r_cold': ('A-anladım... Kusura bakmayın, sizi tutmak istemedim.', "I-I understand... I'm sorry, I didn't mean to hold you up."),
    'greet_met': ('Tekrar merhaba, %name%. Bugün yüzünüz biraz daha dinlenmiş görünüyor.', 'Hello again, %name%. You look a little more rested today.'),
    'greet_dating': ('Geldin! Ş-şey... Sesini duyunca içim hemen ısınıyor, %name%.', "You're here! U-um... Just hearing your voice warms my heart, %name%."),
    'greet_married': ('Hoş geldin, %name%. Çay demlemiştim, oturup biraz soluklanır mısın?', 'Welcome home, %name%. I brewed some tea—will you sit and rest a while?'),
    'greet_cold': ('Şimdi konuşmak istemiyorum. Lütfen yalnız bırakın beni.', "I don't want to talk right now. Please leave me alone."),
    'chat_a': [
        ('Eskiden Byakugan açtığımda bile kendimden şüphe ederdim. Her bakış ağır gelirdi.', 'I used to doubt myself even with my Byakugan active. Every gaze felt heavy.'),
        ('Ama savaş bize şunu öğretti: nazik olmak zayıflık değilmiş.', "But the war taught us something: being gentle isn't weakness."),
    ],
    'chat_b': [
        ('Boş vaktimde tarçınlı çörek yapmayı seviyorum. Kokusu bütün evi sarıyor.', 'In my spare time, I like baking cinnamon rolls. The scent fills the whole house.'),
        ('Bir gün sana da taze pişmişken getirmek isterim, tabii istersen...', "I'd love to bring you some fresh from the oven someday, if you'd like..."),
    ],
    'chat_c': [
        ('Savaştan sonra yetim çocuklar için sık sık köyün kenarına uğruyorum.', 'Since the war, I often visit the edge of the village to check on the orphans.'),
        ('Onların güldüğünü görmek, bütün o karanlık yıllara değmiş gibi hissettiriyor.', 'Seeing them laugh makes all those dark years feel worth enduring.'),
    ],
    'flirt_a': [
        ('Ş-şey... Az önce ne dedin? Kalbim bir anda çok hızlı çarpmaya başladı...', 'U-um... What did you just say? My heart suddenly started racing...'),
        ('Alay etmiyorsun, değil mi? Çünkü sözlerine gerçekten inanmak istiyorum.', "You're not teasing me, are you? Because I really want to believe you."),
    ],
    'flirt_b': [
        ('Öyle birden güzel şeyler söyleme, %name%... Ne diyeceğimi şaşırıyorum.', "Don't say sweet things so suddenly, %name%... I forget how to answer."),
        ('Ama... senden duyunca hiç rahatsız olmuyorum. Hatta gizlice bekliyorum.', "Still... hearing them from you doesn't bother me. In fact, I secretly wait for it."),
    ],
    'confess_you': ('Hinata, geçmişim yarım ama senin yanındayken kendimi tam hissediyorum. Benimle çıkar mısın?', 'Hinata, my past is broken, yet beside you I feel whole. Will you be my girlfriend?'),
    'confess': [
        ('%name%... Ş-şu an ellerim titriyor, kusura bakma.', "%name%... M-my hands are shaking right now, I'm sorry."),
        ("Byakugan'la çakranı her gördüğümde içimdeki boşluk biraz daha küçülüyordu.", 'Every time I saw your chakra with my Byakugan, the emptiness in me grew smaller.'),
        ('Evet... Senin yanında yürümek istiyorum, hem de hiç tereddüt etmeden.', 'Yes... I want to walk beside you, without a single hesitation.'),
    ],
    'propose_you': ('Bu yüzükle sana ömrümü sunuyorum, Hinata. Benimle evlenir misin?', 'With this ring, I offer you the rest of my life, Hinata. Will you marry me?'),
    'propose': [
        ('Bu... bu benim için mi? Gözlerime inanamıyorum, %name%...', "Is this... really for me? I can't believe my eyes, %name%..."),
        ('Geçmişin ne olursa olsun, bundan sonraki her sabahına şahit olmak istiyorum.', 'No matter what your past holds, I want to witness every morning you wake to.'),
        ('Evet! Seninle evlenirim. Ömrüm boyunca elini bırakmam.', "Yes! I'll marry you. I won't let go of your hand for the rest of my life."),
    ],
    'wedding': [
        ("Konoha'nın kiraz çiçekleri altında, rüzgârla savrulan yapraklar arasında sade bir tören kuruluyor.", "Beneath Konoha's cherry blossoms, a quiet ceremony gathers in the drifting breeze."),
        ('Hinata beyaz kimonosunun eteğini tutup derin bir nefes alıyor; gözleri dolu dolu ama dimdik sana bakıyor.', 'Hinata holds the hem of her white kimono and takes a steady breath; tearful yet resolute, she looks up at you.'),
        ('Karanlıkta bile yolunu kaybetme diye elini tutacağım, %name%. İyi günde de yaralı günde de yanındayım.', "I'll hold your hand so you never lose your way in the dark, %name%. Through calm days and scarred ones, I'm yours."),
    ],
    'dark_stay': [
        ('Köylerin yandığını duyduğumda dizlerimin bağı çözüldü, %name%... Neden bu yolu seçtin?', 'When I heard the villages were burning, my knees gave out, %name%... Why did you choose this road?'),
        ('Bu ateşin içinde masumlar var, kalbim paramparça. Ama seni karanlığa tek başına bırakamam.', "Innocent people are caught in that fire, and it breaks my heart. Still, I can't leave you alone in the dark."),
        ('İçindeki o nazik adamı hâlâ görüyorum. Geri dönene kadar yanında kalıp seni tutacağım.', "I can still see that gentle man inside you. I'll stay and hold onto you until you find your way back."),
    ],
    'dark_reject': [
        ('Beş köye savaş açtığını gözlerimle gördüm... Bunca zaman tanıdığımı sandığım kişi bu muydu?', "I've seen the war you brought on the five villages... Was this who I thought I knew all along?"),
        ('Sana inanmak istemiştim ama yanan evlerin dumanı aramızdaki her şeyi boğdu.', 'I wanted to believe in you, yet the smoke of burning homes has choked everything between us.'),
        ("Daha fazla ilerleyemezsin, %name%. Gerekirse Byakugan'ımla yolunu bizzat ben keserim.", "You can't go any further, %name%. If I must, I'll stand in your path with my own Byakugan."),
    ],
    'dark_c_kill': ('Hemen şimdi işini bitir.', 'Strike her down now.'),
    'dark_c_leave': ('Elini indir ve gitmesine izin ver.', 'Lower your hand and let her go.'),
    'dark_kill': [
        ("Tereddüt etmeden ileri atılıyorsun; çeliğin bir anlık parıltıyla Hinata'nın karnını delip geçiyor.", "You lunge without hesitation; in a single flash of steel, your blade pierces straight through Hinata's stomach."),
        ('Gözlerindeki ışık sönmeden önce dizleri bükülüyor ve sessizce toprağa yığılıyor.', 'Her knees buckle before the light leaves her eyes, and she collapses silently to the ground.'),
    ],
    'dark_kill_last': ('Yine de... yüzünde o eski sıcaklığı aradım... %name%...', 'Even now... I still looked for that old warmth in your face... %name%...'),
    'dark_leave': [
        ('Beni bağışladığını sanma. Bir sonraki karşılaşmamızda sana acımayacağım.', "Don't think you've spared me. Next time we meet, I won't hold back."),
        ('Hinata arkasına bile bakmadan sisin içine karışıp gözden kayboluyor.', 'Without glancing back once, Hinata steps into the mist and vanishes from sight.'),
    ],
    'gift_love': ('İnanmıyorum, en sevdiğim bu! Ş-şey, kokusu bile içimi mutlu etmeye yetti!', "I can't believe it—this is my favorite! U-um, even the scent is enough to make me happy!"),
    'gift_like': ('Benim için mi getirdin? Çok naziksin, gerçekten çok beğendim.', "Did you bring this for me? You're so kind—I really like it."),
    'gift_neutral': ('Teşekkür ederim, düşünmen bile benim için çok değerli.', 'Thank you. Even just the thought means a great deal to me.'),
    'gift_dislike': ('Ş-şey... Bunu kabul edemem, sanırım yanlışlıkla çantana karışmış.', "U-um... I can't take this. I think it must have slipped into your bag by mistake."),
    'gift_bouquet': ('Sekiz farklı çiçek... Hepsi bir arada ne kadar zarif duruyor! Bunu ömrümce saklarım.', "Eight different flowers... They look so graceful together! I'll treasure this forever."),
    'gift_wait': ('Bugün zaten hediye verdin, %name%. Daha fazlası beni mahcup eder.', 'You already gave me a gift today, %name%. Any more would embarrass me.'),
    'follow': ('Tabii, seninle gelirim. Arkanda gözün kalmasın, %name%.', "Of course, I'll come with you. You won't have to watch your back alone, %name%."),
    'stay': ('Tamam, burada beklerim. Lütfen kendine dikkat et.', "Alright, I'll wait right here. Please be careful."),
    'hurt': ('Aah! %name%, dur—neden bana saldırıyorsun?!', 'Ah! %name%, stop—why are you attacking me?!'),
    'q1_ask': [
        ('Ş-şey, %name%... Kırmızı bir atkı örüyorum. Bitirmem için bana 6 kırmızı yün getirir misin?', "U-um, %name%... I'm knitting a red scarf. Could you bring me 6 blocks of red wool so I can finish it?"),
        ('Kime mi? Şimdi söylersem... Bitince söylesem olur mu?', "Who's it for? If I tell you now... Could I tell you when it's finished?"),
    ],
    'q1_done': [
        ('Tam altı tane... Teşekkür ederim. Bak, son ilmeği de attım.', "All six... Thank you. Look, that's the last stitch."),
        ('Senin için ördüm, %name%. Geçen gün üşümüştün de ellerini kollarının içine saklamıştın...', 'I made it for you, %name%. You were cold the other day and tucked your hands into your sleeves...'),
        ('Ş-şey... İzin verirsen atkıyı boynuna ben dolayayım.', 'U-um... May I wrap it around your neck?'),
    ],
    'q2_ask': [
        ('Bu gece su kıyısına gelir misin, %name%? Orada seninle konuşmak istiyorum.', "Will you meet me by the water tonight, %name%? I'd like to talk to you there."),
        ('Geceleri kimse görmeden suyun üstünde Yumuşak Yumruk çalışıyorum. Adımlar biraz dansa benziyor...', "I practice Gentle Fist on the water at night, when no one's watching. The steps are a little like a dance..."),
    ],
    'q2_done': [
        ('Geldin... Ay suya vurunca avuçlarımın çıkardığı halkaları görebiliyorum. Duruşumu öyle düzeltiyorum.', "You came... When the moon lights up the water, I can see the ripples from my palms. That's how I correct my stance."),
        ('Eskiden biri kıyıya yaklaşsa hemen dururdum. Senin adımlarını duyunca bu kez durmak istemedim.', 'I used to stop as soon as I heard someone on the shore. When I heard your footsteps, I wanted to keep going.'),
        ('Biraz daha kalır mısın, %name%? En sevdiğim adımı sana göstermek istiyorum.', "Will you stay a little longer, %name%? I'd like to show you my favorite step."),
    ],
    'q3_ask': [
        ('Dikkat et, %name%. Üç Byakugan avcısı... Buradalar. Gözlerimi almaya geldiler.', "Careful, %name%. Three Byakugan hunters... They're here. They've come for my eyes."),
        ('Yanımda dur. Üçünü de durduralım. Yumuşak Yumruk: Çift Aslan Yumrukları!', "Stay with me. Let's stop all three. Gentle Step: Twin Lion Fists!"),
    ],
    'q3_done': [
        ('Üçü de yere serildi... İyi misin, %name%?', 'All three are down... Are you hurt, %name%?'),
        ("Hyuga gözlerinin peşine hep düştüler. Kız kardeşim Hanabi'nin gözlerini çaldıklarında ona bir söz verdim.", "People have always hunted Hyuga eyes. When they stole my little sister Hanabi's eyes, I made her a promise."),
        ('Korksam da sevdiklerimi koruyacağım. Sözümden dönmem, %name%. Benim ninja yolum bu.', "Even when I'm scared, I'll protect the people I love. I keep my word, %name%. That's my ninja way."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Son İlmek', 'The Last Stitch'),
    'j1_story': ('Hinata kırmızı bir atkı örüyor. Atkıyı bitirene kadar kimin için ördüğünü kendine saklamak istiyor.', "Hinata is knitting a red scarf. She wants to keep its recipient a secret until it's finished."),
    'j1_goal': ("Hinata'ya 6 kırmızı yün getir.", 'Bring Hinata 6 blocks of red wool.'),
    'j2_title': ('Ay Işığında Dans', 'A Dance in the Moonlight'),
    'j2_story': ('Hinata geceleri kimse görmeden suyun üstünde Yumuşak Yumruk çalışıyor. Bu kez birini kıyıya davet etti.', "Hinata practices Gentle Fist on the water at night, away from prying eyes. This time, she's invited someone to the shore."),
    'j2_goal': ('Gece olunca Hinata ile konuş.', 'Once night falls, talk to Hinata.'),
    'j3_title': ('Çift Aslan', 'Twin Lions'),
    'j3_story': ("Üç avcı Hinata'nın Byakugan'ını almaya geldi. Hanabi'nin başına gelenleri hatırlayan Hinata, Çift Aslan Yumruklarıyla karşı koyuyor.", "Three hunters have come for Hinata's Byakugan. Remembering what happened to Hanabi, she fights back with her Twin Lion Fists."),
    'j3_goal': ('Yakındaki 3 Byakugan avcısını yen.', 'Defeat the 3 nearby Byakugan hunters.'),
}
NEW = {
    'jealous': [
        ('Ş-şey, %name%... Başka bir kadınla flört ettiğini duydum.', 'U-um, %name%... I heard you were flirting with another woman.'),
        ('Keşke bunu senden duysaydım... Başkasından duyunca ne diyeceğimi bilemedim.', "I wish I'd heard it from you... When someone else told me, I didn't know what to say."),
        ('Sana inanmak istiyorum, %name%. Bana ne olduğunu anlatır mısın?', 'I want to believe you, %name%. Will you tell me what happened?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Hinata. Seni kırdım, güvenini yeniden kazanmak istiyorum.', "I'm sorry, Hinata. I hurt you, and I want to earn back your trust."),
    'jealous_c_end': ('Hinata... Bence ayrılmalıyız.', 'Hinata... I think we should break up.'),
    'forgive': [
        ('Seni affediyorum, %name%... İçim hâlâ acıyor ama sana bir şans daha vermek istiyorum.', 'I forgive you, %name%... It still hurts, but I want to give you another chance.'),
        ('Yarın yine gelir misin? Özründe içten olduğunu bana böyle göster.', 'Will you come back tomorrow? Show me you meant your apology by coming back.'),
    ],
    'leave': [
        ('Sana yeniden güvenmeyi çok istedim... Ama seni affedemiyorum, %name%.', "I wanted so much to trust you again... But I can't forgive you, %name%."),
        ('Ayrılmak istiyorum. Lütfen... şimdi yalnız kalayım.', 'I want to end things. Please... let me be alone for now.'),
    ],
    'repair_done': [
        ('Geldin, %name%... Sözünü tuttun.', 'You came, %name%... You kept your word.'),
        ('Ş-şey... Elini tutabilir miyim? Yeniden yan yana yürümek istiyorum.', 'U-um... Can I hold your hand? I want us to walk side by side again.'),
    ],
    'breakup_you': ('Hinata... Artık seninle birlikte olmak istemiyorum.', "Hinata... I don't want to be with you anymore."),
    'breakup': [
        ('A-anladım... Bunu duymak canımı acıttı, %name%.', 'I-I understand... That hurt to hear, %name%.'),
        ('Biraz yalnız kalabilir miyim? Hoşça kal, %name%.', 'Could I be alone for a little while? Goodbye, %name%.'),
    ],
    'rival': [
        ('Sevgilin olduğunu bilmiyordum, %name%... Bana o güzel şeyleri söylerken keşke bunu da söyleseydin.', "I didn't know you had a girlfriend, %name%... I wish you'd told me that when you were saying all those sweet things to me."),
        ('Sana inanmıştım... Lütfen bir daha benimle öyle konuşma.', "I believed you... Please don't talk to me like that again."),
    ],
    'open_you': ('Hinata, birlikte kalıp başka insanlarla da görüşmemize ne dersin?', 'Hinata, how would you feel about staying together and seeing other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Seninle birlikteysem ikimizin de yalnızca birbirimizle olmasını isterim.', "No, %name%. If I'm with you, I want us both to be with each other exclusively."),
        ('Bunu istediğinden eminsen... ben böyle bir ilişkiye razı olamam.', "If you're sure that's what you want... I can't agree to that kind of relationship."),
    ],
    'gossip': ('Köyde sevgilinden habersiz başka biriyle flört ettiğini duydum, %name%... Umarım bunu senden duyar.', "I heard around the village that you flirted with someone behind your girlfriend's back, %name%... I hope she hears it from you."),
    'after': [
        ('Ş-şey, %name%... Döndüğünden beri göz göze gelince hemen başını çeviriyorsun, bir şey mi oldu?', 'U-um, %name%... You keep looking away when our eyes meet. Did something happen?'),
        ('Bunu sormaya korkuyorum ama... hâlâ benimle olmak istiyor musun?', "I'm scared to ask this, but... do you still want to be with me?"),
    ],
    'after_stay': [
        ('Ben de seninle kalmak istiyorum, %name%... Bunu duymak içimi rahatlattı.', 'I want to stay with you too, %name%... Hearing that puts my heart at ease.'),
        ('İçinde tuttuğun bir şey var, hissediyorum. Elini tutabilir miyim?', "I can feel there's something you're keeping inside. May I hold your hand?"),
    ],
}
