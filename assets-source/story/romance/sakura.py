"""Romance dialogue: sakura (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Şu omuzundaki eski yara... Savaş görmüş birine benziyorsun. Burada yeni misin?', "That old scar on your shoulder... You look like someone who's seen war. Are you new around here?"),
        ("Ben Sakura Haruno. Konoha Hastanesi'nde şifacıyım.", "I'm Sakura Haruno. I'm a medic at the Leaf Hospital."),
        ('Kendini fazla zorlama derim; buraya gelenlerin yarısı inat yüzünden düşüp kalıyor.', "Don't push yourself too hard; half the people who end up in my ward do it out of stubbornness."),
    ],
    'meet_c_warm': ('Tanıştığımıza memnun oldum, Sakura. İşin zor olmalı.', 'Nice to meet you, Sakura. Your work must be exhausting.'),
    'meet_c_play': ('Yarama bakman için bahane aramama gerek kalmadı desene.', "Guess I don't need an excuse to have you check my wounds."),
    'meet_c_cold': ('İyiyim. Kimsenin ilgisine ihtiyacım yok.', "I'm fine. I don't need anyone looking after me."),
    'meet_r_warm': ('Sağ ol. Birinin bunu fark etmesi bile yorgunluğumu alıyor.', 'Thanks. Just having someone notice makes the long shifts lighter.'),
    'meet_r_play': ('Hıh! İyileşmek istiyorsan önce çeneni tutmayı öğren, yabancı.', 'Hmph! If you want patching up, start by watching that smooth talk, stranger.'),
    'meet_r_cold': ('Öyle olsun. Ama kapım yaralanan herkese açık, unutma.', "Suit yourself. Just remember my door's open if you change your mind."),
    'greet_met': ('Selam! Bugün kendine dikkat ediyorsun, değil mi?', "Hey there! You're taking care of yourself today, right?"),
    'greet_dating': ('Sonunda geldin, %name%. Seni görünce bütün yorgunluğum gidiyor.', 'You finally made it, %name%. Seeing you takes all my tiredness away.'),
    'greet_married': ('Hoş geldin, %name%. Çay demlemiştim, gel biraz soluklan.', 'Welcome home, %name%. I just put some tea on—come catch your breath.'),
    'greet_cold': ('İşim başımdan aşkın. Boşuna vaktimi alma.', "I've got patients waiting. Don't waste my time."),
    'chat_a': [
        ("Tsunade-sama'nın yanında yetişmek kolay değildi; tek hatada duvarı kırardı.", "Training under Lady Tsunade wasn't easy—one slip and she'd shatter a wall."),
        ('Ama o sertliğin altında her hastayı kurtarma hırsı vardı. Ben de ondan aldım.', 'Still, beneath that temper was a refusal to lose a single patient. That stayed with me.'),
    ],
    'chat_b': [
        ('Savaştan sonra en çok sessizliğe alışmak zor geldi. Eskiden her gün alarma geçerdik.', 'After the war, getting used to the quiet was the hardest part. We used to live on edge.'),
        ('Şimdi klinikte çocukların gülüşünü duyunca her şeye değdiğini hissediyorum.', 'Now, hearing kids laugh down in the clinic makes every bruise worth it.'),
    ],
    'chat_c': [
        ('İzinli günlerimde çiçekçiye uğrayıp tatlı bir şeyler almayı seviyorum.', 'On my days off, I like stopping by the flower shop and grabbing something sweet.'),
        ('Koca gün çakra harcayınca insanın şekere ihtiyacı oluyor, ne yapayım!', "Spending chakra all day gives a girl a sweet tooth—don't judge me!"),
    ],
    'flirt_a': [
        ('N-ne diyorsun sen öyle birdenbire?!', 'W-what are you saying out of nowhere?!'),
        ('Yüzüm kızarmadı, sadece klinik bugün biraz sıcak, tamam mı!', "I'm not blushing—it's just warm in the ward today, okay!"),
    ],
    'flirt_b': [
        ('Ağzın da yumruğum kadar keskinmiş bakıyorum.', "Looks like your tongue's almost as sharp as my punch."),
        ('...Ama şikâyetçi değilim. Böyle devam et bakalım.', "...Not that I'm complaining. Keep talking like that and see what happens."),
    ],
    'confess_you': ('Sakura, senin yanında nihayet nefes alabildiğimi hissediyorum. Benimle olur musun?', 'Sakura, being beside you is the only time I can truly breathe. Will you be mine?'),
    'confess': [
        ('Aptal... Bunu söylemeni ne zamandır bekliyordum, haberin var mı?', "You idiot... Do you have any idea how long I've been waiting to hear that?"),
        ('Geçmişin ne olursa olsun, gözlerinin içindeki samimiyeti görüyorum, %name%.', 'Whatever your past holds, I know the sincerity in your eyes, %name%.'),
        ('Evet. Bundan sonra yükünü tek başına taşımayacaksın.', "Yes. From today on, you don't have to carry that weight alone."),
    ],
    'propose_you': ('Elimdeki tek gerçek sensin, Sakura. Benimle evlenir misin?', "You're the one real thing I have in this world, Sakura. Will you marry me?"),
    'propose': [
        ('%name%... Ellerim titriyor, normalde hiç titremezler!', "%name%... My hands are shaking, and a medic's hands never shake!"),
        ('Bin kere sorsan bininde de evet derim. Seninle bir yuva kurmak istiyorum.', "Ask me a thousand times and it'll always be yes. I want a home with you."),
        ('Ama söz ver: ne zaman yaralansan benden saklamayacaksın.', "Just promise me one thing—no matter how hurt you get, you'll never hide it from me."),
    ],
    'wedding': [
        ("Konoha'nın tepesindeki yaşlı kiraz ağaçlarının altında, pembe yapraklar rüzgârda süzülüyor.", "Beneath the old cherry trees on Konoha's hillside, pink petals drift on the breeze."),
        ('Şifacı arkadaşları ve birkaç dostun önünde, sade bir yeminin sessizliği çöküyor.', 'In front of a few close friends and fellow medics, a gentle hush settles over the gathering.'),
        ('İyi günde de, en karanlık gecede de elini bırakmayacağım, %name%. Söz veriyorum.', "In bright days and the darkest nights, I won't let go of your hand, %name%. I promise."),
    ],
    'dark_stay': [
        ('Köylerin yandığını duydum, %name%... Kalbim paramparça, inanamıyorum.', "I heard the villages are burning, %name%... My heart's breaking, I can hardly believe it."),
        ('Ama karanlığa düşen birini bırakıp gitmenin ne demek olduğunu bilirim. Ben kalıyorum.', "Still, I know what it costs to abandon someone to the dark. I'm staying."),
        ('Seni durduracak, gerekirse elini tutacak tek kişi ben olsam bile yanındayım.', "Even if I'm the last person left to pull you back—and heal what's left—I won't leave."),
    ],
    'dark_reject': [
        ('Köyleri ateşe verip masumları ezerken gözlerinin içine nasıl bakayım, %name%?', 'How am I supposed to look you in the eyes while you burn villages to ash, %name%?'),
        ('Ben insanları yaşatmak için ant içtim, yakıp yıkan birinin yanında duramam.', "I swore an oath to save lives. I can't stand beside someone tearing the world apart."),
        ('Yolumdan çekil. Bir adım daha atarsan seni kendi ellerimle durdururum!', "Step out of my way. Take one more step toward Konoha and I'll stop you myself!"),
    ],
    'dark_c_kill': ('Onu hemen indir', 'Strike her down now'),
    'dark_c_leave': ('Bırak gitsin', 'Let her go'),
    'dark_kill': [
        ("Kılıcın bir anda parlıyor; çelik, Sakura'nın karnına saplanıyor.", "Your blade flashes in an instant, steel piercing straight through Sakura's stomach."),
        ('Gözleri şaşkınlıkla açılıyor, nefesi kesilip kiraz yapraklarının üstüne düşüyor.', 'Her eyes widen in shock; her breath catches as she collapses onto the ground.'),
    ],
    'dark_kill_last': ('Niye... %name%... seni kurtarabilirdim...', 'Why... %name%... I could have saved you...'),
    'dark_leave': [
        ('Bir gün kendine geldiğinde, etrafında kimse kalmamış olacak.', "When you finally wake up from this, there won't be anyone left beside you."),
        ('Sakura yumruklarını sıkıp karanlık yola doğru uzaklaşıyor.', 'Sakura clenches her fists and disappears down the darkened road.'),
    ],
    'gift_love': ('Bunu gerçekten benim için mi getirdin?! Çok sevindim, harikasın!', 'You really brought this for me?! I love it—thank you so much!'),
    'gift_like': ('Çok düşüncelisin, teşekkür ederim. Moralimi yerine getirdin.', "That's really thoughtful of you, thank you. You just made my day."),
    'gift_neutral': ('Sağ ol, işime yarar. Düşünmen yeter.', "Thanks, this'll come in handy. It was nice of you."),
    'gift_dislike': ('Buna dokunmamı beklemiyorsun herhalde? Şifacıya böyle şey verilir mi!', "You can't seriously expect me to take that! Never hand a medic something like this!"),
    'gift_bouquet': ('Sekiz farklı çiçek... Bunu kendi ellerinle mi topladın? Kokusu muhteşem!', 'Eight different flowers... Did you gather all of these yourself? It smells amazing!'),
    'gift_wait': ('Bugünlük hediyemi aldım zaten. Kendini bu kadar yorma, olur mu?', "You already gave me something today. Don't spoil me too much, okay?"),
    'follow': ('Tamam, çantamı aldım. Yolda yaralanırsan yanındayım!', "Alright, I've got my med-kit. If you get hurt out there, I've got your back!"),
    'stay': ('Anlaşıldı, burada bekleyeceğim. Dikkatli ol ve çabuk dön.', "Got it, I'll wait right here. Stay safe and come back soon."),
    'hurt': ('Ne yapıyorsun sen?! Aklını mı kaçırdın?!', "What do you think you're doing?! Have you lost your mind?!"),
    'q1_ask': [
        ('Hastanede bir çocuk var. Pansuman yaparken canı yanıyor, yine de sesini çıkarmıyor. Yanık merhemimiz de bitti.', "There's a kid at the hospital who won't make a sound when I change his dressings, even when it hurts. And we're out of burn salve."),
        ('Bana 4 Ay Çiçeği getirir misin, %name%? Tsunade-sama onlarla yanık merhemi yapmayı öğretmişti.', 'Can you bring me 4 Moonflowers, %name%? Lady Tsunade taught me how to make burn salve with them.'),
    ],
    'q1_done': [
        ('Dördü de burada! Sağ ol, %name%. Merhemi bir sonraki pansumana yetiştiririm.', 'All four! Thanks, %name%. I can have the salve ready before his next dressing change.'),
        ('Az önce canı yanarsa elimi sıkmasını söyledim. Ufaklık bir sıktı, parmaklarımı zor açtım!', 'I told him to squeeze my hand if it hurt. The little guy squeezed so hard I could barely pry my fingers loose!'),
        ('Bu sefer sen de yanımda durur musun? Çiçekleri kimin getirdiğini bilsin istiyorum.', 'Will you stay with me this time? I want him to meet the person who brought the flowers.'),
    ],
    'q2_ask': [
        ('%name%, çadırın girişine bak! Üç haydut ninja! İçeridekiler yataktan bile kalkamıyor!', "%name%, by the tent flap! Three rogue ninja! The patients inside can't even get out of bed!"),
        ('Sen şu yandakileri tut! Ortadaki benim. Hastalarıma el sür de göreyim... Shannaro!', 'Keep those two off the sides! The one in the middle is mine. Just try and touch my patients... Shannaro!'),
    ],
    'q2_done': [
        ('Hıh! Bir yumrukta yere serildi. Çadırın direğini de az kalsın söküyordum... Hastalar iyi, değil mi?', "Hmph! One punch and he was down. Almost took out the tent pole too... The patients are all right, aren't they?"),
        ('Dur, %name%. Kolunu ver. O sıyrığı gördüm, saklamaya çalışma.', "Hold still, %name%. Give me your arm. I saw that scrape, so don't try to hide it."),
        ('Bir an arkama bakacak vaktim olmadı. Sonra seni girişte gördüm. İyi ki yanımdaydın.', "I didn't have a second to look behind me. Then I saw you at the entrance. I'm glad you were there."),
    ],
    'q3_ask': [
        ('%name%, kirazlar çiçek açmış. Benimle kiraz korusuna gelir misin? Nöbetim bitti, acelemiz yok.', "%name%, the cherry trees are in bloom. Will you walk to the grove with me? My shift's over. We can take our time."),
        ('Sen önden yürü, ben geliyorum. Ağaçların altına varınca sana bir şey anlatacağım.', "Lead the way. I'll tell you something when we get under the trees."),
    ],
    'q3_done': [
        ('Sakura, kiraz çiçeği demek. Küçükken adımı severdim ama alnımla dalga geçerlerdi. Ben de kâkülümle kapatırdım.', "Sakura means cherry blossom. I liked my name as a kid, but they teased me about my forehead. I'd hide it under my bangs."),
        ('Bir gün Ino bana kırmızı bir kurdele verdi. Saçımı geriye toplamamı söyledi. Hâlâ hatırlıyorum, ne kadar utanmıştım!', 'One day Ino gave me a red ribbon and told me to tie my hair back. I still remember how embarrassed I was!'),
        ('Bugünü ben de hatırlamak istiyorum, %name%. Şey... Elimi tutsana. Öyle bakıp durma!', 'I want to remember today too, %name%. Um... Take my hand already. Quit staring!'),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Yanık Merhemi', 'Burn Salve'),
    'j1_story': ('Hastanede yanık merhemi tükendi. Sakura, küçük hastasının bir sonraki pansumanına merhem yetiştirmek istiyor.', "The hospital has run out of burn salve. Sakura wants to make a fresh batch before her young patient's next dressing change."),
    'j1_goal': ("Sakura'ya 4 Ay Çiçeği getir.", 'Bring Sakura 4 Moonflowers.'),
    'j2_title': ('Çadıra Baskın', 'Raid on the Medic Tent'),
    'j2_story': ('Üç haydut ninja revir çadırına saldırdı. Sakura, ayağa kalkamayan hastalarını korumak için çadırın önüne çıktı.', "Three rogue ninja are raiding the medic tent. Sakura stands between them and the patients who can't get out of bed."),
    'j2_goal': ('Revir çadırının önündeki 3 haydut ninjayı yen.', 'Defeat the 3 rogue ninja outside the medic tent.'),
    'j3_title': ('Kirazlar Açınca', 'When the Cherries Bloom'),
    'j3_story': ('Kirazlar çiçek açtı. Sakura, koruda baş başa kaldıklarında çocukluğundan bir anıyı paylaşmak istiyor.', 'The cherry trees are in bloom. Sakura wants to share a childhood memory once they have the grove to themselves.'),
    'j3_goal': ("Sakura'yla çiçek açmış bir yere (kiraz korusu, çiçekli orman ya da çayır) git ve orada onunla konuş.", 'Take Sakura somewhere in bloom (a cherry grove, flower forest or meadow) and talk to her there.'),
}
NEW = {
    'jealous': [
        ('Başka birine yürüdüğünü duydum, %name%. Doğru mu?', 'I heard you were hitting on someone else, %name%. Is it true?'),
        ('Gözümün içine bak da söyle, %name%. Ne dedin ona?', 'Look me in the eye and tell me, %name%. What did you say to her?'),
        ('Ben sana güveniyordum, %name%... Aklından ne geçiyordu senin?', 'I trusted you, %name%... What were you thinking?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Sakura. Seni incittim, bahanem yok.', "I'm sorry, Sakura. I hurt you, and I have no excuse."),
    'jealous_c_end': ('Sakura... Bence ayrılmalıyız.', 'Sakura... I think we should break up.'),
    'forgive': [
        ('Peki, seni affediyorum, %name%. Ama hâlâ canım yanıyor, anlıyor musun?', 'All right, I forgive you, %name%. But it still hurts, you know?'),
        ('Yarın yine gel. Sözünde dur da özründe samimi olduğunu göreyim.', 'Come back tomorrow. Keep your word and show me you meant that apology.'),
    ],
    'leave': [
        ('Keşke affedebilsem, %name%... Ama sana yeniden güvenemem.', "I wish I could forgive you, %name%... But I can't trust you again."),
        ('Buraya kadar, %name%. Ayrılıyoruz.', "This is as far as we go, %name%. We're breaking up."),
    ],
    'repair_done': [
        ('Geldin... Sözünde durdun, %name%.', 'You came... You kept your word, %name%.'),
        ('Hadi, ver elini. Yeniden deneyelim, olur mu?', "Come on, give me your hand. Let's try again, okay?"),
    ],
    'breakup_you': ('Sakura, ayrılmak istiyorum. Artık birlikte olmak istemiyorum.', "Sakura, I want to break up. I don't want us to be together anymore."),
    'breakup': [
        ('N-ne? Böyle birdenbire mi söylüyorsun, %name%?', "W-what? You're telling me this just like that, %name%?"),
        ('Kararın buysa... Peki. Şimdi beni biraz yalnız bırak, olur mu?', "If that's what you've decided... All right. Leave me alone for a bit, okay?"),
    ],
    'rival': [
        ('Sevgilin varmış, %name%. Benimle flört ederken bunu söylemek aklına gelmedi mi?', "So you have a girlfriend, %name%. Didn't it occur to you to tell me while you were flirting with me?"),
        ('Hıh... Ben de seni ciddiye almıştım. Bir daha bana öyle konuşma, tamam mı?', "Hmph... And here I was taking you seriously. Don't talk to me like that again, okay?"),
    ],
    'open_you': ('Sakura, birlikte kalıp başka insanlarla da görüşsek ne dersin?', 'Sakura, how would you feel about staying together and seeing other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Ben ikimizin de sadece birbirimizle olmasını istiyorum.', 'No, %name%. I want it to be just the two of us.'),
        ('Bu konuda fikrim değişmez. Sen bunu istiyorsan, yollarımızı ayıralım.', "I won't change my mind about this. If that's what you want, let's go our separate ways."),
    ],
    'gossip': ('Sevgilinin arkasından başkasına yürümüşsün, öyle duydum... Senden bunu beklemezdim, %name%.', "I heard you hit on someone else behind your girlfriend's back... I expected better of you, %name%."),
    'after': [
        ('Dur, %name%, yüzüme bak. Döndüğünden beri gözlerin dalıp gidiyor, neyin var?', "Hold on, %name%, look at me. You've been staring into space since you got back. What's wrong?"),
        ('Seni böyle görünce içim içimi yiyor... Hâlâ benimle olmak istiyor musun?', 'Seeing you like this is eating me up... Do you still want to be with me?'),
    ],
    'after_stay': [
        ('Peki, %name%, ben de seninle kalmak istiyorum. Ama gözlerinden belli, bir şey saklıyorsun.', "All right, %name%, I want to stay with you too. But I can see in your eyes that you're hiding something."),
        ('Hadi, ver elini. Yanımda iyiymiş gibi yapmana gerek yok, tamam mı?', "Come on, give me your hand. You don't have to pretend you're fine around me, okay?"),
    ],
}
