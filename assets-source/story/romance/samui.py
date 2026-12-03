"""Romance dialogue: samui (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Adımını gizlemeye çalışmıyorsun, değil mi? Seni yoldan beri fark ettim.', "You weren't trying to hide your footsteps, were you? I spotted you down the road."),
        ('Ben Samui, Bulut Köyü joniniyim. Kısaca konuşalım.', "I'm Samui, Cloud Village jonin. Keep it brief."),
        ('Yüzün yabancı, ama duruşun savaş görmüş biri gibi. Yine de sakin görünüyorsun.', 'Your face is unfamiliar, yet you carry yourself like a veteran. Still, you seem calm.'),
    ],
    'meet_c_warm': ('Sakin birine benziyorsun. Ben %name%, tanıştığıma sevindim.', "You seem composed. I'm %name%, glad to meet you."),
    'meet_c_play': ('Kısa kes diyorsun ama sesin fena değil. Ben %name%.', "Short and sweet, huh? I'm %name%, and I like your style."),
    'meet_c_cold': ('Ben %name%. Lafı uzatmaya zaten niyetim yok.', "I'm %name%. I wasn't planning to waste words anyway."),
    'meet_r_warm': ('İyi. Gürültücü biri olmaman güzel, %name%.', "Good. It's nice that you aren't loud, %name%."),
    'meet_r_play': ('Gereksiz iltifatlara gerek yok. ...Yine de fena değildi, %name%.', 'No need for empty flattery. ...Still, not bad, %name%.'),
    'meet_r_cold': ('Güzel. Zamanımı boşa harcamayan insanları severim.', "Good. I appreciate people who don't waste my time."),
    'greet_met': ('%name%. İşin varsa kısa ve net söyle.', '%name%. If you need something, make it quick and clear.'),
    'greet_dating': ('Geldin demek, %name%. Yanımda biraz dur, acelem yok.', "You're here, %name%. Stay a moment, I'm in no rush."),
    'greet_married': ('Hoş geldin, %name%. Bugün hava serin, senin için çay demledim.', "Welcome back, %name%. It's cool today, so I brewed you some tea."),
    'greet_cold': ('Seninle konuşacak pek bir şeyim yok. Uzak dur.', 'I have nothing to say to you. Keep your distance.'),
    'chat_a': [
        ('Kardeşim Atsui en ufak şeyde ateşlenir, bağırıp durur.', 'My brother Atsui fires up over the smallest thing and shouts non-stop.'),
        ('Bense soğukkanlı kalmayı severim. Gürültü işleri sadece zorlaştırır.', 'I prefer staying cool-headed. Noise only makes things harder.'),
    ],
    'chat_b': [
        ("Bulut Köyü'nün yüksek tepeleri rüzgarlıdır ama insanın kafasını toplar.", "Cloud Village's high peaks are windy, but they clear your head."),
        ('Görevden dönünce sessizce sıcak çay içmek en iyisi.', 'After a mission, drinking hot tea in quiet is the best part.'),
    ],
    'chat_c': [
        ('Savaş sonrası devriye tutmak eskisinden farklı; artık barışı kolluyoruz.', "Patrolling after the war feels different; now we're guarding peace."),
        ('Sen de çok şey yaşamışsın, %name%. Gözlerin bunu gizlemiyor.', "You've been through a lot too, %name%. Your eyes don't hide it."),
    ],
    'flirt_a': [
        ('Bana bu kadar yakın durmana gerek yok... Gerçi rahatsız değilim.', "You don't need to stand quite this close... Though I don't mind."),
        ('Soğukkanlılığımı bozmaya çalışıyorsan, az kalsın başarıyordun.', "If you're trying to break my composure, you almost had me."),
    ],
    'flirt_b': [
        ('İnsanlar beni buz gibi sanır, sen ise kolayca gülümsetiyorsun.', "People think I'm ice-cold, yet you make me smile so easily."),
        ('Sadece sen olduğun için izin veriyorum. Fazla şımarma.', "I only allow this because it's you. Don't let it go to your head."),
    ],
    'confess_you': ('Samui, sessizliğin bile bana huzur veriyor. Benimle olur musun?', 'Samui, even your silence brings me peace. Will you be with me?'),
    'confess': [
        ('...Bunu doğrudan söyleyeceğini tahmin etmeliydim.', "...I should have guessed you'd say it straight out."),
        ('Normalde duygulardan uzak dururum. Ama senin yanında kendimi güvende hissediyorum.', 'Normally I keep my distance from feelings. Yet beside you, I feel safe.'),
        ('Tamam, %name%. Artık seninleyim. Sözümü geri almam.', "Alright, %name%. I'm yours from now on. I don't take back my word."),
    ],
    'propose_you': ('Kalan ömrümü senin yanında yürümek istiyorum, Samui. Benimle evlenir misin?', 'I want to walk the rest of my life beside you, Samui. Will you marry me?'),
    'propose': [
        ('...Kalbim hiç bu kadar hızlı atmamıştı. Bunu beklemiyordum.', "...My heart has never raced like this. I didn't expect this."),
        ('Geçmişin gölgeleri umurumda değil, %name%. Ben bugünkü seni seçtim.', "The shadows of the past don't matter, %name%. I chose who you are today."),
        ('Evet. Bu yüzüğü takacağım ve hep yanında kalacağım.', "Yes. I'll wear this ring, and I'll stay by your side."),
    ],
    'wedding': [
        ("Bulut Köyü'nün sisli zirvelerinde, rüzgarın sustuğu taş bir terasta sade bir tören kurulur.", "High on Cloud Village's misty peaks, a quiet ceremony gathers on a stone terrace."),
        ("Sadece birkaç yakın dost ve Atsui'nin zor tuttuğu gözyaşları vardır.", 'Only a few close friends attend, while Atsui barely holds back his tears.'),
        ('Çok söz vermem, %name%. Ama fırtınada da sükunette de sırtını ben kollayacağım.', "I won't make grand speeches, %name%. In storm or calm, I'll watch your back."),
    ],
    'dark_stay': [
        ('Beş köye savaş açtığını ve köylerin yandığını duydum. Soğukkanlılığım bile sarsıldı.', 'I heard you declared war on the five villages, and towns are burning. Even my calm shook.'),
        ("Bulut Köyü'ne olan borcumu biliyorum. Ama kalbim seni bırakmaya izin vermiyor.", "I know my duty to Cloud Village. Still, my heart won't let me walk away from you."),
        ('Adımı sileceğim, %name%. Yanında kalıp seni bu ateşten çekip çıkarmaya çalışacağım.', "I'll cast aside my rank, %name%. I'm staying to pull you back from this fire."),
    ],
    'dark_reject': [
        ('Köyleri ateşe verdiğini öğrendim, %name%. Bunu görmezden gelemem.', "I learned you set the villages ablaze, %name%. I can't look away from this."),
        ('Sana güvenmiştim. Soğukkanlı birinin arkasında bu kadar yıkım olmamalıydı.', "I trusted you. Someone so composed shouldn't leave this much ruin behind."),
        ('Burada bitti. Bir adım daha atarsan seni kılıcımla ben durdururum.', "We're done here. Take one more step, and I'll stop you with my blade."),
    ],
    'dark_c_kill': ('Şimdi onu indir', 'Strike her down now'),
    'dark_c_leave': ('Bırak gitsin', 'Let her go'),
    'dark_kill': [
        ('Göz açıp kapayıncaya kadar kılıcını savuruyorsun; çelik karnına saplanıyor.', 'In the blink of an eye you lunge; your blade pierces through her stomach.'),
        ('Samui sessiz bir nefes verip dizlerinin üstüne çöküyor.', 'Samui lets out a quiet breath and sinks to her knees.'),
    ],
    'dark_kill_last': ('...Yanılmışım. Sen... hiç soğukkanlı değilmişsin.', '...I was wrong. You were never... calm at all.'),
    'dark_leave': [
        ('Beni sağ bıraktın. Ama bir dahaki sefere kılıcımı esirgemem, %name%.', "You let me walk away. Next time, I won't hold back my blade, %name%."),
        ('Samui ardına bakmadan sisin içine karışıp kayboluyor.', 'Without looking back, Samui slips into the mist and vanishes.'),
    ],
    'gift_love': ('Tam bana göre. Zevkin sandığımdan da iyiymiş, %name%.', 'Just my style. Your taste is better than I thought, %name%.'),
    'gift_like': ('Güzel seçim. Teşekkür ederim, %name%.', 'Good choice. Thank you, %name%.'),
    'gift_neutral': ('Fena değil. Düşünmen yeter.', 'Not bad. The thought counts.'),
    'gift_dislike': ('Bunu ciddi ciddi bana mı uzattın? Geri al şunu.', 'Did you seriously just hand me that? Take it back.'),
    'gift_bouquet': ('Sekiz çiçek mi? Bu kadar zahmete girmene gerek yoktu... ama çok güzel.', "Eight flowers? You didn't have to go to that trouble... it's lovely."),
    'gift_wait': ('Bugün zaten bir şey verdin, %name%. Yarına sakla.', 'You already gave me something today, %name%. Save it for tomorrow.'),
    'follow': ('Tamam. Arkandayım, yolu göster.', "Alright. I'm behind you, lead the way."),
    'stay': ('Anlaşıldı. Burayı ben kollarım, işini bitirip dön.', "Understood. I'll watch this spot until you get back."),
    'hurt': ('Ne yaptığını sanıyorsun?! Kılıcını benden uzak tut!', "What do you think you're doing?! Keep your blade off me!"),
    'q1_ask': [
        ('Bulut sınırında devriyedeyim. Üç kaçak ninja üstümüze geliyor.', "I'm on patrol at the Cloud border. Three rogue ninja are coming right at us."),
        ('Atsui olsa çoktan üçünün arasına dalmıştı. Sen yanımda kal. Üçünü de indirelim.', "Atsui would be in the middle of all three by now. Stay with me. Let's take them down."),
    ],
    'q1_done': [
        ('Üçü de yerde. İşte buna soğukkanlılık derim.', 'All three down. Now that was cool.'),
        ('Atsui hep arkasını benim kollayacağımı bilir. Bugün benim sırtımı sen kolladın, %name%. Sağ ol.', "Atsui knows I'll always watch his back. Today you watched mine, %name%. Thanks."),
    ],
    'q2_ask': [
        ('Sınır devriyesinin mühür düzeneği bozuldu. Onarmak için iki Çakra Kristali gerek.', "The border patrol's sealing gear is down. I need two Chakra Crystals to fix it."),
        ('Ben nöbette kalacağım. İki kristali bana getir, %name%.', "I'll hold the post. Bring me both crystals, %name%."),
    ],
    'q2_done': [
        ('İkisi de sağlam. Birini buraya, ötekini de... Tamam. Mühür tuttu.', "Both intact. One goes here, the other... There. The seal's holding."),
        ('Atsui şimdi bütün karakola yetiştiğini duyururdu. Ben sana çay koyayım. Biraz otur, %name%.', "Atsui would tell the whole outpost you came through. I'll pour you some tea. Sit with me a while, %name%."),
    ],
    'q3_ask': [
        ('Bugün nöbetim yok. Seninle karlı bir yere gitmek istiyorum, %name%. Soğuk hava bana iyi gelir.', "I'm off duty today. I'd like to go somewhere snowy with you, %name%. The cold suits me."),
        ('Yolu sen göster. Ben peşinden gelirim. Kara varınca konuşuruz.', "You lead. I'll follow. We'll talk when we reach the snow."),
    ],
    'q3_done': [
        ('Burası tam bana göre. Çocukken Atsui karda koşup dururdu. Ben de bir yere düşecek diye adımlarını dinlerdim.', "This is my kind of place. Atsui used to run wild in the snow. I'd listen for his steps in case he took a fall."),
        ('Bugün de senin adımlarını dinledim. Bir ara durdun. Yanına yetişmemi bekliyormuşsun.', 'Today I listened to yours. You stopped for a moment. You were waiting for me to catch up.'),
        ('Bu yürüyüşü ben hatırlayacağım, %name%. Sen de hatırla isterim. ...Biraz daha yanımda kal.', "I'll remember this walk, %name%. I'd like you to remember it too. ...Stay with me a little longer."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Sınır Nöbeti', 'Border Watch'),
    'j1_story': ('Üç kaçak ninja sınır devriyesine saldırır. Samui, %name% ile omuz omuza karşı koyar.', 'Three rogue ninja rush the border patrol. Samui stands with %name% to meet them.'),
    'j1_goal': ('Bulut sınırında saldıran üç kaçak ninjayı yen.', 'Defeat the three rogue ninja attacking at the Cloud border.'),
    'j2_title': ('Sınır Mührü', 'The Border Seal'),
    'j2_story': ('Devriyenin mühür düzeneği bozulur. Samui nöbette kalıp kristalleri getirmesi için %name%’e güvenir.', "The patrol's sealing gear fails. Samui holds the post and counts on %name% to bring the crystals."),
    'j2_goal': ('Samui’ye iki Çakra Kristali getir.', 'Bring Samui two Chakra Crystals.'),
    'j3_title': ('Karda Ayak İzleri', 'Tracks in the Snow'),
    'j3_story': ('Samui, nöbeti olmadığı bir gün %name% ile karlı bir yere gitmek ister.', 'On her day off, Samui asks %name% to take her somewhere snowy.'),
    'j3_goal': ('Samui’yle karlı bir bölgeye gidip orada onunla konuş.', 'Travel with Samui to a snowy region and speak to her there.'),
}
NEW = {
    'jealous': [
        ('%name%. Başka bir kadına kur yaptığını duydum.', '%name%. I heard you were flirting with another woman.'),
        ('Sana güvenmiştim. ...Bunu senden duymak isterdim.', "I trusted you. ...I wish I'd heard it from you."),
        ('Açık söyle, %name%. Hâlâ benimle olmak istiyor musun?', 'Tell me straight, %name%. Do you still want to be with me?'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Samui. Seni kırdım, bir daha olmayacak.', "I'm sorry, Samui. I hurt you, and it won't happen again."),
    'jealous_c_end': ('Samui, sanırım ayrılmamız daha iyi.', 'Samui, I think we should break up.'),
    'forgive': [
        ('...Tamam, %name%. Seni affediyorum.', '...Alright, %name%. I forgive you.'),
        ('Yarın gel. Bu sözü ciddiye aldığını görmek istiyorum.', 'Come back tomorrow. I want to see that you mean what you said.'),
    ],
    'leave': [
        ('Özrünü duydum, %name%. ...Ama seni affedemiyorum.', "I heard your apology, %name%. ...But I can't forgive you."),
        ('Burada bitti. Biraz yalnız kalmak istiyorum.', "It's over. I'd like to be alone for a while."),
    ],
    'repair_done': [
        ('Geldin demek, %name%. Sözünde durdun.', "You're here, %name%. You kept your word."),
        ('Çay demledim. ...Gel, barışalım.', "I made tea. ...Come here. Let's make up."),
    ],
    'breakup_you': ('Samui, artık seninle olmak istemiyorum. Ayrılalım.', "Samui, I don't want to be with you anymore. Let's break up."),
    'breakup': [
        ('...Anladım, %name%. Açıkça söylediğin için sağ ol.', '...I understand, %name%. Thanks for telling me straight.'),
        ('Şimdi git. ...Biraz yalnız kalayım.', 'Go now. ...Give me a moment alone.'),
    ],
    'rival': [
        ('Sevgilin olduğunu öğrendim, %name%. Bana kur yapmadan önce söyleyebilirdin.', "I found out you have a girlfriend, %name%. You could've told me before you started flirting with me."),
        ('...Bir an hoşuma gitmişti. Bundan sonra mesafemizi koruyalım.', "...For a moment I liked it. Let's keep our distance from now on."),
    ],
    'open_you': ('Samui, açık ilişkiye ne dersin? Birlikte kalıp başka insanlarla da görüşebilir miyiz?', 'Samui, how would you feel about an open relationship? Could we stay together and see other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Ben açık ilişki istemiyorum.', "No, %name%. I don't want an open relationship."),
        ('Seninle olmak istiyorum. Benim için bu, sadece birbirimizle olmak demek.', 'I want to be with you. To me, that means being with each other exclusively.'),
    ],
    'gossip': ('Sevgilinin arkasından başkasına kur yaptığını duydum, %name%. Senden daha iyisini beklerdim.', "I heard you flirted with someone else behind your girlfriend's back, %name%. I expected better from you."),
    'after': [
        ('%name%, döndüğünden beri dalgınsın. Bir şey mi oldu?', "%name%, you've been distracted since you got back. Did something happen?"),
        ('...Açık soracağım. Hâlâ benimle olmak istiyor musun?', "...I'll ask you straight. Do you still want to be with me?"),
    ],
    'after_stay': [
        ('...Tamam, %name%. Ben de seninle kalmak istiyorum.', '...All right, %name%. I want to stay with you too.'),
        ('Söylemediğin bir şey var, görüyorum. Çay demledim, gel yanıma otur.', "I can see there's something you're keeping to yourself. I made tea, so come sit beside me."),
    ],
}
