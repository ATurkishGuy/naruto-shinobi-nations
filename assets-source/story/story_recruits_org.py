"""The organisations asked as a whole on the Red Road (26 Nov 2026): the Akatsuki (Pain), the Seven Swordsmen (Zabuza), the Sound (Orochimaru).
Drafted by Codex (gpt-6.2-sol, medium), checked by hand. "Whisper" lines are Akari."""

R_ORG = {
    "org_akatsuki": dict(
        start=[
            ("narrator", "Kızıl bulutlu pelerinlerin görüldüğü söylenen yıkık su değirmenine gidiyorsun. Pain içeride, Konan yanında.", "You follow rumours of red-cloud cloaks to a ruined watermill. Pain is inside with Konan at his side."),
        ],
        meet=[
            ("you", "Beş köye savaş açacağım. Akatsuki'yi Kızıl Yol'da yanımda istiyorum.", "I will wage war on the five villages. I want the Akatsuki beside me on the Red Road."),
            ("rec_konan", "Yahiko, Nagato ve ben Akatsuki'yi barış için kurduk. Buraya savaş istemeye gelen ilk kişi sen değilsin.", "Yahiko, Nagato and I founded the Akatsuki for peace. You are not the first person to come here asking for war."),
            ("rec_org_akatsuki", "Akatsuki'nin çalışması için para gerek. Otuz iki altın külçe getir. Kakuzu saysın, sonra konuşuruz.", "The Akatsuki needs money to operate. Bring thirty-two gold ingots. Kakuzu will count them, then we will talk."),
        ],
        task=("Akatsuki'nin kasası için Kakuzu'ya 32 altın külçe ver.", "Give Kakuzu 32 gold ingots for the Akatsuki's funds."),
        done=[
            ("rec_kakuzu", "Otuz iki. Hepsi kasaya girdi.", "Thirty-two. All of it goes in the treasury."),
        ],
        ask=[
            ("rec_org_akatsuki", "Kuyruklu canavarların gücü bir sonraki savaşı başlamadan durdurabilir. Sen o güçle ne yapacaksın?", "The power of the tailed beasts can stop the next war before it begins. What will you do with that power?"),
            ("rec_konan", "Köyler korkudan silahlarını indirdiğinde Yahiko'nun barışından geriye ne kalacak?", "When the villages lay down their weapons out of fear, what will be left of Yahiko's peace?"),
        ],
        right=[
            ("\"Savaş bitince evine dönmek isteyenlerin mektupları ölülerin cebinde kalıyor. Köyler bir daha saldırmaya korkarsa Yahiko'nun istediği barışı kurmak için vaktimiz olur.\"", "\"When a war ends, the letters of people who wanted to go home stay in dead men's pockets. If the villages are afraid to strike again, we will have time to build the peace Yahiko wanted.\""),
            ("\"Kinkaku'yla Ginkaku'nun Dokuz Kuyruk'un etini yediğini hâlâ anlatıyorlar. Ben kendi adımı duyurmak için gelmedim. Canavarların gücü Akatsuki'de kalsın. Beş köy bir daha savaşa kalkışırsa karşısında ne bulacağını bilsin.\"", "\"They still tell how Kinkaku and Ginkaku ate the Nine-Tails' flesh. I did not come to make a name for myself. Let the Akatsuki keep the beasts' power. Let the five villages know what they will face if they start another war.\""),
        ],
        wrong=(
            "\"Beş köy yıkılınca kuyruklu canavarları salıveririz. Bizi durduracak bir ordu kalmadığında barış da gelir.\"",
            "\"Once the five villages fall, we will release the tailed beasts. Peace will come when there is no army left to stop us.\"",
        ),
        yes=[
            ("rec_org_akatsuki", "Öyleyse Akatsuki'nin tamamı Kızıl Yol'a katılacak. Köyler bir daha savaş açmadan önce ne kaybedeceklerini düşünecekler.", "Then the whole Akatsuki will join the Red Road. The villages will think about what they stand to lose before they start another war."),
            ("whisper", 'Üç gün demiştin, baba. Üçüncü gece ayak sesi duydum. Bir an sensin sandım. Senden nefret ediyorum.', 'You said three days, Dad. On the third night I heard footsteps. For a moment I thought it was you. I hate you.'),
        ],
        no=[
            ("rec_org_akatsuki", "Köyleri yıkınca savaşın biteceğini sanıyorsun. Akatsuki bu savaşa katılmayacak.", "You think the war will end once you tear down the villages. The Akatsuki will take no part in it."),
            ("narrator", "Konan, Pain'le birlikte çıkıyor. Bazı üyelerle tek tek konuşma şansın hâlâ var.", "Konan leaves with Pain. You may still get a chance to speak to some of the members one by one."),
        ],
    ),
    "org_swordsmen": dict(
        start=[
            ("narrator", "Yedi Kılıç Ustası'ndan sağ kalanların toplandığı söylentisi seni Kirigakure'nin eski talim alanına götürüyor. Zabuza sahanın ortasında.", "Rumours that the surviving Seven Ninja Swordsmen have gathered lead you to Kirigakure's old training ground. Zabuza stands in the middle of the yard."),
        ],
        meet=[
            ("narrator", "Raiga, sırtında taşıdığı Ranmaru'yu kuru bir basamağa oturtuyor. Çocuk, sen daha sisin içindeyken başını sana çeviriyor.", "Raiga sets Ranmaru down on a dry step. The boy turns his head towards you while you are still in the mist."),
            ("you", "Beş köye savaş açacağım. Yedi Kılıç Ustası'nın hepsine teklifim var.", "I will wage war on the five villages. I have an offer for all of the Seven Ninja Swordsmen."),
            ("rec_org_swordsmen", "Önce benimle dövüş. Canımı yarıya indirdiğinde dur. O zaman seni hepimiz dinleriz.", "Fight me first. Stop when I am down to half health. Then we will all hear you out."),
        ],
        task=("Düelloda Zabuza'nın canını yarıya indir ve dur.", "Reduce Zabuza to half health in a duel, then stop."),
        done=[
            ("narrator", "Geri çekiliyorsun. Zabuza kılıcının ucunu toprağa dayıyor.", "You step back. Zabuza rests the tip of his blade on the ground."),
            ("rec_org_swordsmen", "Tam vaktinde durdun. Şimdi konuş.", "You stopped right on time. Now talk."),
        ],
        ask=[
            ("rec_org_swordsmen", "Kanlı Sis'te bu unvanı ne pahasına taşıdığımızı biliyor musun? Savaşın bitince kılıçlarımıza kim hükmedecek?", "Do you know what it cost us to carry this title in the Bloody Mist? When your war is over, who will command our blades?"),
        ],
        right=[
            ("\"Bir köy rütbesi için eve dönmem gereken gün dönmedim. Sizin unvanınızın bedeliniyse siz ödediniz. Kılıçları kimin taşıyacağına siz karar verirsiniz.\"", "\"I stayed away the day I should have come home for the sake of a village rank. You paid for your title yourselves. You decide who carries the blades.\""),
            ("\"Sis, emir uğruna yanındakini öldürmeyi öğretti. Ben sizinle birlikte savaşmaya geldim. Bir kılıç ustasının ötekine el kaldırmasını isteyeceksem o emri kendim vermeye gelirim. Karşıma çıkma hakkınız da var.\"", "\"The Mist taught you to kill the person beside you on command. I came to fight alongside you. If I ever ask one of you to raise a sword against another, I will give that order to your faces. You have the right to stand against me.\""),
        ],
        wrong=(
            "\"Savaş bitince size Sis'te eski yetkilerinizi geri veririm. Kılıçları kime teslim edeceğinizi de yeni köy yönetimi söyler.\"",
            "\"When the war ends, I will restore your old authority in the Mist. The new village leadership will tell you who gets the swords.\"",
        ),
        yes=[
            ("rec_org_swordsmen", "Duydunuz. Kılıçlar bizde kalır. Kızıl Yol'a hepimiz giriyoruz.", "You heard him. The blades stay with us. All of us are joining the Red Road."),
            ("whisper", 'O dur deyince durdun. Eve dönmek için bir günün vardı, baba. O günü bir rütbeye sattın. Senden nefret ediyorum.', 'He told you to stop and you stopped. You had a day to come home, Dad. You sold it for a rank. I hate you.'),
        ],
        no=[
            ("rec_org_swordsmen", "Bir daha köyün kılıcımızı elimizden almasına izin vermeyiz. Yedi Kılıç Ustası teklifini reddediyor.", "We will never let the village take our swords from us again. The Seven Ninja Swordsmen refuse your offer."),
            ("narrator", "Zabuza talim alanından çıkarken ötekiler dağılıyor. Bazılarıyla sonradan tek tek konuşabilirsin.", "The others disperse as Zabuza leaves the training ground. You may still speak to some of them individually later."),
        ],
    ),
    "org_sound": dict(
        start=[
            ("narrator", "Yer altına deney malzemesi taşındığı söylentisini izleyip Orochimaru'nun sığınağına varıyorsun.", "You follow rumours of experimental supplies being carried underground and reach Orochimaru's hideout."),
        ],
        meet=[
            ("narrator", "Guren, Yukimaru'yu arkasına alıyor. Gozu ve Rinji geçidin iki yanına çekiliyor.", "Guren moves Yukimaru behind her. Gozu and Rinji move to either side of the passage."),
            ("you", "Beş köye savaş açacağım. Kızıl Yol'a Ses'in tamamını çağırıyorum.", "I will wage war on the five villages. I am inviting all of the Sound to join the Red Road."),
            ("rec_kimimaro", "Orochimaru-sama nereye giderse ben de oraya giderim.", "Wherever Lord Orochimaru goes, I follow."),
            ("rec_org_sound", "Öyle mi? Önce deneylerim için on altı cam şişe ve sekiz örümcek gözü getir. Kabuto'ya ver.", "Is that so? First bring sixteen glass bottles and eight spider eyes for my experiments. Give them to Kabuto."),
        ],
        task=("Orochimaru'nun deneyleri için Kabuto'ya 16 cam şişe ve 8 örümcek gözü ver.", "Give Kabuto 16 glass bottles and 8 spider eyes for Orochimaru's experiments."),
        done=[
            ("rec_kabuto", "On altı şişe, sekiz göz. Orochimaru-sama, tezgâhı hazırlıyorum.", "Sixteen bottles, eight eyes. Lord Orochimaru, I will prepare the bench."),
        ],
        ask=[
            ("rec_org_sound", "Bütün jutsuları öğrenmek için bir ömür yetmez. Ben de ömrümü uzatmanın yolunu arıyorum. Köylerin düştüğü gün deneklerime ve çalışmalarıma ne olacak?", "One lifetime is too short to learn every jutsu. So I am looking for a way to extend mine. What happens to my subjects and my research the day the villages fall?"),
        ],
        right=[
            ("\"Köyler düştükten sonra da tezgâhın açık kalır. Bir insanın adının kayıtlarda numaraya dönüştüğünü gördüm. Yine de o kapıyı açık tutacaksam kararın bana ait olduğunu bilirim.\"", "\"Your workbench stays open after the villages fall. I have seen a person's name become a number in a ledger. If I keep that door open anyway, I know the choice is mine.\""),
            ("\"Senin aradığın şey benim savaşımdan uzun sürecek. Kabuto'yla çalışmanız için yer ayırırım. Kimimaro senin için canını verir. Guren ise Yukimaru'yu koruyor. İkisine de aynı emri verip aynı cevabı beklemem.\"", "\"What you are looking for will outlast my war. I will set aside a place for you and Kabuto to work. Kimimaro would give his life for you. Guren is protecting Yukimaru. I will not give them both the same order and expect the same answer.\""),
        ],
        wrong=(
            "\"Yasak jutsular savaşta işimize yarar. Kazanınca deneyleri bitiririz. Ölümsüzlük için onca insanı gözden çıkarmana o zaman gerek kalmaz.\"",
            "\"Forbidden jutsu will serve us in the war. Once we win, we will end the experiments. Then you will have no need to sacrifice so many people for immortality.\"",
        ),
        yes=[
            ("rec_org_sound", "Güzel. Ses'in tamamı Kızıl Yol'a katılıyor. Kabuto, malzemeleri topla. Çalışmaya orada devam ederiz.", "Good. All of the Sound will join the Red Road. Kabuto, gather the supplies. We will continue our work there."),
            ("whisper", 'Kapıdaki adamın önünde annemi bir çizik için çağırdın, baba. Sonra adını silip ona on dört dediler. Şimdi bir başkasının adını silsinler diye tezgâh kuruyorsun. Senden nefret ediyorum.', 'You called Mother over a scratch in front of the man at the gate, Dad. Then they erased her name and called her Fourteen. Now you are setting up a bench so they can erase someone else\'s name. I hate you.'),
        ],
        no=[
            ("rec_org_sound", "Savaşın bitti diye benim işim bitmez. Ses, Kızıl Yol'a katılmayacak.", "My work does not end because your war does. The Sound will not join the Red Road."),
            ("narrator", "Kabuto seni çıkışa götürüyor. Ses'ten bazılarıyla tek tek konuşmak hâlâ mümkün.", "Kabuto walks you to the exit. You may still speak to some of the Sound individually."),
        ],
    ),
}
