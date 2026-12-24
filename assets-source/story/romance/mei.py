"""Romance dialogue: mei (written by Gemini 4 Hydrogen, checked by Claude, 2 Dec 2026)."""
TEXT = {
    'meet': [
        ('Sislerin içinde bile senin gibi dikkatli yürüyen birini gözden kaçırmam.', "Even in the mist, I don't miss someone who walks as carefully as you."),
        ("Burada Mizukage olarak değil, sadece Mei Terumi olarak konuşalım. Kolundaki mühürle gelen yolcunun adını kendi ağzından duyabilir miyim?", "Let's talk here not as Mizukage, just as Mei Terumi. May I hear the name of the traveller with the sealed arm from your own lips?"),
        ("Sakın 'geç kaldım' ya da 'yaşlı' gibi bir kelime etme de, güzel sohbetimiz bozulmasın.", "Just don't say anything about being 'late' or 'old,' and our lovely chat won't go up in steam."),
    ],
    'meet_c_warm': ("Adım %name%. Böyle zarif bir Mizukage'yle tanışmak onurdur.", "I'm %name%. Meeting such a graceful Mizukage is an honour."),
    'meet_c_play': ('%name%. Bence senin için hiçbir şeye geç kalınmış değil.', "I'm %name%. I'd say it's never too late where you're concerned."),
    'meet_c_cold': ('%name%. Sadece işim için buradayım, Mizukage.', "%name%. I'm only here on business, Mizukage."),
    'meet_r_warm': ('Ne naziksin, %name%. Uzun zamandır böyle içten bir söz duymamıştım.', "How courteous, %name%. It's been a long time since I heard such sincere words."),
    'meet_r_play': ("'Geç' kelimesini duydum sanki... Neyse, cüretin hoşuma gitti, %name%.", "Did I just hear the word 'late'... Well, I do like your nerve, %name%."),
    'meet_r_cold': ('Anlıyorum. İşse iş, ama köyümün sınırlarında gözüm hep üzerindedir.', "I see. Business is business, though my eyes stay sharp within my village's borders."),
    'greet_met': ('Hoş geldin, %name%. Konsey evrakları arasında iyi bir mola oldun.', "Welcome, %name%. You're a nice break from all these council papers."),
    'greet_dating': ('%name%, sonunda geldin! Gel de biraz yüzün gülsün, özledim seni.', "%name%, you're finally here! Come closer and smile for me, I missed you."),
    'greet_married': ('Hoş geldin, sevgilim. Bugün köyün yükünü bırakıp sadece sana bakayım.', "Welcome back, my love. Let me set the village's burdens aside and just look at you."),
    'greet_cold': ('Soğuk bir rüzgâr esti sandım, meğer senmişsin. Kısa kes, işim başımdan aşkın.', "I thought a cold wind blew in, and it's just you. Make it brief, I'm busy."),
    'chat_a': [
        ('Kanlı Sis günlerini geride bırakmak için çok savaştık. Şimdi çocukların korkmadan yürüdüğünü görmek her şeye değiyor.', 'We fought hard to leave the Bloody Mist days behind. Seeing children walk without fear now makes it all worth it.'),
        ('Savaş senin yüzünde de izler bırakmış, %name%. İkimiz de biraz huzuru hak ediyoruz.', 'War left marks on you too, %name%. We both deserve a little peace.'),
    ],
    'chat_b': [
        ("Konseydeki yaşlılar hâlâ 'evlilik ne zaman' diye fısıldaşıyor. Az daha Lav Elementi'yle çaylarını ısıtacaktım!", "The elders still whisper about when I'm getting married. I nearly warmed their tea with Lava Release!"),
        ('Yanlış anlama—acele etmiyorum. Sadece... doğru kişiyi beklemek bazen yorucu olabiliyor.', "Don't get me wrong—I'm not rushing. It's just... waiting for the right person gets tiring sometimes."),
    ],
    'chat_c': [
        ("Savaştan sonra çay içip sakin bir limanı seyretmek gibisi yok. Sis Köyü'nün havası bile yumuşadı sanki.", "After the war, nothing beats sipping tea by a quiet harbour. Even the Mist's air feels gentler now."),
        ('Eskiden tek gücüm yıkımdı—lav ve buhar. Şimdi onu kurmak için kullanmayı seviyorum.', 'My power used to be only for destruction—lava and boil. Now I like using it to build.'),
    ],
    'flirt_a': [
        ('Dur bir dakika... Az önce bana iltifat mı ettin, yoksa kulağım yanlış mı duydu?', 'Wait a second... Did you just flirt with me, or are my ears playing tricks?'),
        ('Devam et bakalım, %name%. Yüzümün kızarmasına izin vermeyeceğim... en azından çok fazla değil.', "Go on then, %name%. I won't let myself blush... at least not too much."),
    ],
    'flirt_b': [
        ('Böyle sakin sesle konuşup kalbimi hızlandırman hiç adil değil, biliyorsun değil mi?', "Speaking in that calm voice while making my heart race isn't fair at all, you know."),
        ("Bir Mizukage'yi eritmek kolay değildir, ama Kaynama Elementi'mi zorluyorsun.", "It's no easy feat melting a Mizukage, yet you're testing my Boil Release."),
    ],
    'confess_you': ('Mei, senin yanında geçmişin yükünü unutuyorum. Benimle olur musun?', 'Mei, beside you I forget the weight of my past. Will you be mine?'),
    'confess': [
        ('Bunu... gerçekten bana mı söylüyorsun, %name%? Kalbim bir an durdu sandım.', 'Are you... really saying that to me, %name%? I thought my heart stopped for a second.'),
        ('Yıllarca beklediğim cümleyi bu kadar sade söylemen haksızlık ama... evet, elbette!', "It's unfair to say the words I waited years for so simply, yet... yes, of course!"),
        ('Artık o yaşlı konsey üyelerine gülümseyerek bakabilirim. Sakın sözünden dönme, tamam mı?', "Now I can smile right back at those nagging elders. Don't you dare take it back, alright?"),
    ],
    'propose_you': ('Kalan ömrümü seninle paylaşmak istiyorum, Mei. Benimle evlenir misin?', 'I want to share the rest of my life with you, Mei. Will you marry me?'),
    'propose': [
        ('Yüzük mü... %name%, ellerim titriyor. Yemin ederim bu kez ağlamayacağım dedim ama...', "A ring... %name%, my hands are shaking. I swore I wouldn't cry this time, and yet..."),
        ('Evlilik! Sonunda doğru adamla, doğru zamanda! Evet, bin kez evet!', 'Marriage! At last, with the right man at the right time! Yes, a thousand times yes!'),
        ('Bu yüzük parmağımdayken dünyanın bütün yükünü sırtlanabilirim. Seni çok seviyorum.', 'With this ring on my finger, I can carry the whole world. I love you so much.'),
    ],
    'wedding': [
        ("Sis Köyü'nün sakin iskelesinde akşam sisi suya değerken küçük, sıcak bir tören kuruluyor.", 'On the quiet Mist Village pier, as evening fog kisses the water, a small, warm ceremony gathers.'),
        ("Fenerlerin turuncu ışığı Mei'nin gülümsemesine vuruyor; dalgalar bile o gece usulca dinliyor.", "Lanterns cast warm amber across Mei's smile; even the waves seem to hush and listen."),
        ('Elimi hiç bırakma, %name%. Dünü silemeyiz ama yarınları birlikte kurmaya söz veriyorum.', "Never let go of my hand, %name%. We can't erase yesterday, but I vow to build every tomorrow with you."),
    ],
    'dark_stay': [
        ('Köylerin yandığını, bu savaşın senin elinden çıktığını öğrendim... Kalbim parçalandı, %name%.', 'I learned the villages are burning, that this war is your doing... It tore my heart apart, %name%.'),
        ("Sis Köyü'nün Mizukage'si seni durdurmalıydı. Ama ben... o koltuğu da unvanı da bırakıyorum.", "The Mizukage of the Mist should have stopped you. Yet I... I'm laying down that title and that seat."),
        ('Bu karanlığı affedemem, ama seni tek başına cehenneme de gönderemem. Yanında kalacağım.', "I can't forgive this darkness, yet I won't let you walk into hell alone. I'm staying with you."),
    ],
    'dark_reject': [
        ('Beş köye savaş açtığını, masumların yandığını duydum! Benim tanıdığım adam bu muydu?!', 'I heard you waged war on the five villages, burning the innocent! Was this who I knew?!'),
        ("Kanlı Sis'in küllerinden yeni bir dünya kurdum; senin o eski kabusu geri getirmene izin vermem.", "I built a new world from the Bloody Mist's ashes; I won't let you drag that nightmare back."),
        ('Yolun buradaysa artık karşımdasın, %name%. Bir adım daha atarsan seni lavlarımla durdururum!', 'If this is your path, then you stand against me, %name%. One more step, and my lava will stop you!'),
    ],
    'dark_c_kill': ('Sözünü bitirmeden kılıcını çek ve vur.', 'Draw your blade and strike before she moves.'),
    'dark_c_leave': ('Elini indir; gitmesine izin ver.', 'Lower your hand; let her go.'),
    'dark_kill': [
        ("Göz açıp kapayıncaya kadar atılıyorsun; kılıcın soğuk çeliği Mei'nin karnından geçip gidiyor.", "You lunge in a blink; the cold steel of your blade drives straight through Mei's stomach."),
        ('Dudaklarından tek bir nefes dökülüyor; Beşinci Mizukage sisin içine sessizce yığılıyor.', 'A single breath escapes her lips; the Fifth Mizukage collapses silently into the mist.'),
    ],
    'dark_kill_last': ('Demek... benim için de çok geç kalmışsın, %name%...', 'So... even for me, you were too late, %name%...'),
    'dark_leave': [
        ('Seni bağışlayacağımı sanma. Savaş meydanında karşılaştığımızda merhamet bekleme, %name%.', "Don't think I'll spare you. When we meet on the battlefield, expect no mercy, %name%."),
        ('Mei ardına bakmadan sisin içine karışıyor; aranızdaki son sıcaklık da soğuyup gidiyor.', 'Mei vanishes into the mist without looking back; the last warmth between you turns cold.'),
    ],
    'gift_love': ('Bunu gerçekten benim için mi getirdin?! Bayılırım, %name%, yüzümde güller açtırdın!', "Did you really bring this for me?! I adore it, %name%—you've made my whole day!"),
    'gift_like': ('Çok zarif bir seçim, teşekkür ederim. Zevkinden hiç şüphem yoktu zaten.', 'A lovely choice, thank you. I never doubted your taste for a second.'),
    'gift_neutral': ('Düşünmen yeter, %name%. Teşekkür ederim, kenara kaldırayım.', "It's the thought that counts, %name%. Thank you, I'll set it aside."),
    'gift_dislike': ("Şaka mı yapıyorsun? Bunu elimde tutarsam Kaynama Elementi'mle eritmek zorunda kalırım.", "Are you joking? If I hold onto this any longer, I'll have to melt it with Boil Release."),
    'gift_bouquet': ('Sekiz çiçekli buket... Biri bana hiç böyle bir şey vermemişti. Gerçekten... çok mutluyum.', "An eight-flower bouquet... Nobody has ever given me something like this. I'm truly... so happy."),
    'gift_wait': ('Bugünlük hediyeni aldım bile, aceleci olma. Yarın yine gelirsin, değil mi?', "I already got your gift today—no need to rush. You'll come back tomorrow, won't you?"),
    'follow': ('Konsey biraz bensiz idare etsin. Seninle yola çıkmak çok daha keyifli.', 'The council can manage without me for a bit. Travelling with you is much more enjoyable.'),
    'stay': ('Peki, burada bekleyeceğim. Ama sakın beni fazla bekletme, yoksa... anlarsın ya.', "Very well, I'll wait here. Just don't keep me waiting too long, or else... you know."),
    'hurt': ('Ne yaptığını sanıyorsun?! Bir daha elini kaldırırsan seni eritirim!', "What do you think you're doing?! Raise a hand to me again and I'll melt you!"),
    'q1_ask': [
        ('Huysuz ihtiyarların çayına biraz tat katalım, %name%. Bana 2 şişe bal getirir misin?', 'A little honey might sweeten those grumpy elders up, %name%. Would you bring me 2 honey bottles?'),
        ('Ao\'ya da bir fincan ayıracağım. Bütün gün kapımda nöbet tutuyor, bir yudum sıcak çayı hak etti.', "I'll pour Ao a cup too. He's been guarding my door all day. He's earned a hot cup of tea."),
    ],
    'q1_done': [
        ('Sağ ol, %name%. Ao, ne dedin? Geç mi kalmışım? Ha, çay gecikmiş.', "Thank you, %name%. Ao, what was that? I'm late? Oh, the tea's late."),
        ('Ao, canım, şu gülümsemeyi iyi hatırla. Bir daha o lafı edersen çayını lavla ısıtırım.', "Ao, dear, remember this lovely smile. Say that word again and I'll warm your tea with lava."),
        ('%name%, sen fincanını al da yanıma otur. İhtiyarlar gelmeden iki yudum içelim.', "Take your cup and sit with me, %name%. We've got time for a sip or two before the elders arrive."),
    ],
    'q2_ask': [
        ('Benimle deniz kıyısına yürür müsün, %name%? Bugün biraz deniz havası almak istiyorum.', 'Walk with me to the Mist Village shore, %name%? I could use a little sea air today.'),
        ('Sen önden git, ben arkandayım. Kumsala varınca seslen bana. Sana bir şey göstereceğim.', "You lead, I'll follow. Call me when we reach the beach. I want to show you something."),
    ],
    'q2_done': [
        ('Şu çocuklara bak. Dalgadan kaçıyorlar, sonra dönüp bir daha üstüne koşuyorlar.', 'Look at those children. They run from a wave, then turn right around and chase the next one.'),
        ('Kanlı Sis günlerinde çocuklara birbirlerini öldürmeyi öğretiyorduk. O devri kapatırken hep böyle bir gün hayal ettim.', 'In the Bloody Mist, we taught children to kill each other. When I put an end to those days, this was what I dreamed of.'),
        ('Biliyorum, geçmişin aklına gelmiyor. Belki bugünü hatırlarsın, %name%. Gel, ayakkabılarını çıkar.', "I know you can't remember your past. Maybe you'll remember today, %name%. Come on, take your shoes off."),
    ],
    'q3_ask': [
        ('%name%, hemen yanıma! Dört Kanlı Sis artığı etrafımızı sardı. Eski kanlı düzeni geri istiyorlar.', '%name%, with me, now! Four Bloody Mist holdouts have us surrounded. They want their old ways back.'),
        ('Dördünü de durduralım. Lav Elementi ile önlerini keseceğim. Buharı görürsen uzak dur, o Kaynama Elementi.', "We have to stop all four. I'll cut them off with Lava Release. Give the steam a wide berth. That's my Boil Release."),
    ],
    'q3_done': [
        ('Dördü de yere serildi. Yarın çocuklar yine sahile inebilir. Sağ ol, %name%.', 'All four are down. The children can go back to the beach tomorrow. Thank you, %name%.'),
        ('Az önce kolumdan tuttun ya... Bir an, konseydekiler ne derse desin, artık evde kalmaktan korkmadığımı fark ettim.', "When you took my arm just now... I realised I wasn't afraid of ending up alone anymore, whatever the elders might say."),
        ('Elimi bir daha tutar mısın? Bu kez acelemiz yok.', "Will you take my hand again? We've got time now."),
    ],
}
# her own three quests (user, 3 Dec 2026: "each romance its own, true to her anime self"; StoryRomance.ALL steps); the quest journal
JOURNAL = {
    'j1_title': ('Ballı Çay', 'Tea with Honey'),
    'j1_story': ('Mei, huysuz konsey üyelerine ballı çay demleyecek. Kapıda nöbet tutan Ao\'ya da bir fincan ayırıyor.', "Mei plans to sweeten the grumpy elders' tea. She's saving a cup for Ao, who's on guard outside her door."),
    'j1_goal': ('Mei\'ye 2 şişe bal getir.', 'Bring Mei 2 honey bottles.'),
    'j2_title': ('Sis Dağılınca', 'When the Mist Lifts'),
    'j2_story': ('Mei, %name% ile deniz kıyısına yürümek ve Kanlı Sis devrinden sonra köyünde nelerin değiştiğini ona göstermek istiyor.', 'Mei wants to walk to the shore with %name% and show him how her village has changed since the Bloody Mist.'),
    'j2_goal': ('Mei ile deniz kıyısına git ve orada onunla konuş.', 'Walk Mei to the seashore and talk to her there.'),
    'j3_title': ('Kanlı Sisin Son İzleri', 'Remnants of the Bloody Mist'),
    'j3_story': ('Eski acımasız düzeni geri getirmek isteyen dört Kanlı Sis artığı, Mei ile senin etrafını sarıyor.', 'Four Bloody Mist holdouts surround Mei and %name%, determined to bring back the old regime.'),
    'j3_goal': ('Etrafınızı saran 4 Kanlı Sis artığını yen.', 'Defeat the 4 Bloody Mist holdouts surrounding you.'),
}
NEW = {
    'jealous': [
        ('Başka bir kadınla flört ettiğini duydum, %name%. Doğru mu?', 'I heard you were flirting with another woman, %name%. Is it true?'),
        ('Keşke bunu senden duysaydım. Başkasından duyunca insanın aklına neler geliyor, biliyor musun?', "I wish I'd heard it from you. Do you know what goes through your mind when you hear it from someone else?"),
        ('Bir dakika... Yüzüme bak, %name%. Şimdi söyle, ne oldu?', 'Wait a moment... Look at me, %name%. Now tell me what happened.'),
    ],
    'jealous_c_sorry': ('Özür dilerim, Mei. Seni incittim, bunun bahanesi yok.', "I'm sorry, Mei. I hurt you, and there's no excuse for it."),
    'jealous_c_end': ('Mei, bence burada bitirelim.', 'Mei, I think we should end things here.'),
    'forgive': [
        ('Peki, %name%. Canım hâlâ yanıyor ama seni affediyorum.', 'All right, %name%. It still hurts, but I forgive you.'),
        ('Yarın yanıma gel. Bu özrü lafta bırakmayacağını göster bana, tamam mı?', 'Come see me tomorrow. Show me you meant that apology, all right?'),
    ],
    'leave': [
        ('Özrünü duydum, %name%. Keşke içimden seni affetmek gelse.', 'I heard your apology, %name%. I wish I felt like I could forgive you.'),
        ('Sesim daha fazla titremeden söyleyeyim... buraya kadar.', "Let me say it before my voice shakes any more... we're done."),
    ],
    'repair_done': [
        ('Tam zamanında geldin, %name%. Bugün bu lafı söylemek ne güzelmiş.', "You're right on time, %name%. It feels good to say that today."),
        ('Sözünü tuttun, sevgilim. Gel de elini tutayım... özledim seni.', 'You kept your word, my love. Come here and let me hold your hand... I missed you.'),
    ],
    'breakup_you': ('Mei, ayrılmak istiyorum. Böyle devam edemem.', "Mei, I want to break up. I can't go on like this."),
    'breakup': [
        ('Ah... Bir an yanlış duydum sandım, %name%.', "Oh... For a moment I thought I'd misheard you, %name%."),
        ('Peki. Müsaade et de çayımı bu sefer yalnız içeyim.', 'All right. Let me have my tea alone this time.'),
    ],
    'rival': [
        ('Bir sevgilin varmış, %name%. Benim yüzüm kızarmadan önce söyleseydin keşke.', "So you have a girlfriend, %name%. I wish you'd told me before you made me blush."),
        ('Bundan sonra işin düşerse gelirsin. O tatlı lafları da sevgiline sakla, olur mu?', 'From now on, come see me if you have business here. And save that sweet talk for your girlfriend, all right?'),
    ],
    'open_you': ('Mei, açık ilişkiye ne dersin? Birlikte kalıp başkalarıyla da görüşebilir miyiz?', 'Mei, how about an open relationship? Could we stay together and see other people too?'),
    'open_refuse': [
        ('Hayır, %name%. Ben sevdiğim adamla baş başa bir hayat istiyorum.', 'No, %name%. I want a life with the man I love, just the two of us.'),
        ('Elimi tutacaksan ikimizin de bunu istemesi gerek. Ben bu konuda fikrimi değiştirmem.', "If you're going to hold my hand, we both need to want that. I won't change my mind about it."),
    ],
    'gossip': ('Sevgilinin arkasından başkasıyla flört ettiğini duydum, %name%. Umarım bu kez konseydekiler fazla dedikodu yapıyordur.', "I heard you flirted with someone behind your girlfriend's back, %name%. I hope the council's been gossiping a little too freely this time."),
    'after': [
        ('Bir dakika, sevgilim... Döndüğünden beri yüzün hiç gülmedi, ne oldu sana?', "Wait a moment, my love... You haven't smiled since you got back. What happened?"),
        ('Yüzüme bak, %name%. Hâlâ benimle olmak istiyor musun?', 'Look at me, %name%. Do you still want to be with me?'),
    ],
    'after_stay': [
        ('Ah, %name%... Bunu duymayı ne kadar istediğimi sesimden anladın herhâlde.', 'Oh, %name%... I bet you can hear how much I wanted you to say that.'),
        ('Ben de seni yanımda istiyorum, sevgilim. İçinde tuttuğun şey hâlâ canını yakıyor, gel sarılayım sana.', "I want you by my side too, my love. Whatever you're holding inside still hurts, so come here and let me hold you."),
    ],
}
