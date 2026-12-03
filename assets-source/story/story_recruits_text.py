"""The words of the Red Road's recruits (story_recruits.py). Drafted by Codex (gpt-6.1-sol) on 25 Nov 2026, then edited by hand.
"Whisper" lines are shown as Akari (the reveal of chapter 5)."""

R = {
    "itachi": dict(
        start=[
            ("narrator", "Konoha sınırındaki terk edilmiş nöbet yerinde birini görüyorsun. Itachi, boş yola bakıyor.", "You spot someone at an abandoned watch post on Konoha's border. Itachi watches the empty road."),
        ],
        meet=[
            ("narrator", "Kuru bir dal ayağının altında kırılıyor. Itachi dönmüyor.", "A dry twig snaps beneath your foot. Itachi does not turn."),
            ("rec_itachi", "Yaklaştığını duydum. Ne istiyorsun?", "I heard you approaching. What do you want?"),
            ("you", "Beş köye savaş açacağım. Teşkilatımda sana yer var.", "I will wage war on the five villages. There is a place for you in my organisation."),
            ("rec_itachi", "Önce beklemeyi öğren. Şu ağaçların gerisinden izle. Ben ayrılana kadar hiçbir şeye karışma.", "First, learn to wait. Watch from behind those trees. Interfere with nothing until I leave."),
        ],
        task=("Itachi'yi bir süre uzaktan izle; karışma.", "Watch Itachi from a distance for a while; do not interfere."),
        done=[
            ("narrator", "Bekliyorsun. Yol boş kalıyor. Sonunda Itachi başını sana çeviriyor.", "You wait. The road stays empty. At last, Itachi turns towards you."),
            ("rec_itachi", "Her sessizliği bir emirle doldurmadın. Güzel.", "You did not fill every silence with an order. Good."),
        ],
        ask=[
            ("rec_itachi", "Aileni kaybetmişsin gibi konuşuyorsun. Benden ne yapmamı istiyorsun?", "You speak like someone who has lost a family. What do you want me to do?"),
        ],
        right=[
            ("\"Ailemi kaybettim. Onlar için temiz kalamadım. Yanına gelecek adamı böyle bil.\"", "\"I lost my family. I could not keep my hands clean for them. Know that about the man you would join.\""),
            ("\"Kirli emirleri sana verip kendimi masum saymayacağım. Kararlarımın yükü bende kalacak.\"", "\"I will not give you dirty orders and call myself innocent. The weight of my decisions will remain mine.\""),
        ],
        wrong=(
            "\"Konoha'ya karşı hesabını benim savaşımda kapatabilirsin. Sana o fırsatı veririm.\"",
            "\"You can settle your score with Konoha in my war. I can give you that chance.\"",
        ),
        yes=[
            ("rec_itachi", "Kendi ellerine bakabiliyorsun. Yanında yürüyeceğim. Emirlerin hakkında susacağımı sanma.", "You can look at your own hands. I will walk beside you. Do not expect silence about your orders."),
            ("whisper", 'Ailesini kendi eliyle kaybetmiş bir adam. Ne güzel, baba. Kendine bir ayna buldun.', 'A man who lost his family by his own hand. How nice, Dad. You found yourself a mirror.'),
        ],
        no=[
            ("rec_itachi", "Konoha'ya duyduğum şeyi intikam sanıyorsan beni anlamamışsın.", "If you think what I feel towards Konoha is revenge, you have not understood me."),
            ("narrator", "Itachi sınır yoluna iniyor. Arkasından seslenmiyorsun.", "Itachi descends to the border road. You do not call after him."),
        ],
    ),
    "kisame": dict(
        start=[
            ("narrator", "Nehir kıyısındaki kayalarda kılıç izleri var. Kisame, yıkılmış iskelenin ucunda bekliyor.", "Sword marks scar the riverside rocks. Kisame waits at the end of a broken jetty."),
        ],
        meet=[
            ("rec_kisame", "Köy arması yok. Cenazeni kime teslim edeceğiz bakalım?", "No village insignia. Who would we deliver your remains to, then?"),
            ("you", "Beş köye savaş açacak bir teşkilat kuruyorum. Sana geldim.", "I am building an organisation to wage war on the five villages. I came for you."),
            ("narrator", "Kisame gülümsüyor. Kılıcının ucu iskele tahtasına sürtünüyor.", "Kisame smiles. His sword tip scrapes the jetty's boards."),
            ("rec_kisame", "Önce dövüşelim. Canımın yarısını alabilirsen konuşuruz. O noktada durmayı da bil.", "First, we fight. Take half my strength and we can talk. Know when to stop, too."),
        ],
        task=("Düelloda Kisame'nin canını yarıya indir.", "Reduce Kisame to half health in a duel."),
        done=[
            ("narrator", "Kılıcını indiriyor. Nehrin sesini yeniden duyuyorsun.", "He lowers his sword. You can hear the river again."),
            ("rec_kisame", "Eh. Davetiyeni okumaya değer buldum.", "Well. Your invitation may be worth reading."),
        ],
        ask=[
            ("rec_kisame", "Bana da barış masalı mı anlatacaksın? Bu savaştan ne istiyorsun?", "Will you tell me a fairy tale about peace, too? What do you want from this war?"),
        ],
        right=[
            ("\"İntikam istiyorum. Buna daha güzel bir ad bulmadım.\"", "\"I want revenge. I have no prettier name for it.\""),
            ("\"Beş köyün düzenini yıkmak istiyorum. Sonrasında temiz bir dünya vaat edemem.\"", "\"I want to tear down the five villages' order. I cannot promise a clean world afterwards.\""),
        ],
        wrong=(
            "\"Senin gibi sadık bir savaşçıya güveniyorum. Sen yanımdayken davamızın doğruluğunu kim sorgular?\"",
            "\"I trust a loyal warrior like you. With you beside me, who could question the justice of our cause?\"",
        ),
        yes=[
            ("rec_kisame", "Çirkin bir cevap. En azından süslememişsin. Varım.", "An ugly answer. At least you did not dress it up. I am in."),
            ("whisper", 'Kan istiyor. Sen de. Beni o hücrede unuttuğun gün de kan istiyordun.', 'He wants blood. So do you. You wanted blood the day you forgot me in that cell, too.'),
        ],
        no=[
            ("rec_kisame", "Kılıcımı istiyorsun, ama önce beni kendi sözlerinle sarhoş edeceksin. O oyunu biliyorum.", "You want my sword, but first you would get me drunk on your words. I know that game."),
            ("narrator", "Kılıcını omzuna alıp kıyı boyunca uzaklaşıyor.", "He shoulders his sword and walks away along the bank."),
        ],
    ),
    "deidara": dict(
        start=[
            ("narrator", "Taş yolunun üstündeki uçurumda beyaz kil kırıntıları buluyorsun. Yukarıdan sabırsız bir ses geliyor.", "You find white clay crumbs on the cliff above the Stone road. An impatient voice comes from overhead."),
        ],
        meet=[
            ("rec_deidara", "Aşağıda dikilme. Manzarayı kapatıyorsun, hm.", "Do not stand down there. You are blocking the view, hm."),
            ("you", "Beş köye savaş açıyorum. Sanatını benim teşkilatımda gösterebilirsin.", "I am going to war against the five villages. You can show your art with my organisation."),
            ("rec_deidara", "Gösteri siparişi vermek kolay. Peşimdeki dört Taş ninjası bütün keyfimi kaçırdı.", "Easy to order a show. Those four Stone ninja chasing me have ruined my mood."),
            ("rec_deidara", "Önce onları yen. İşime rahatça döneyim, un.", "Defeat them first. Let me get back to my work, un."),
        ],
        task=("Deidara'nın peşindeki 4 Taş ninjasını yen.", "Defeat the 4 Stone ninja pursuing Deidara."),
        done=[
            ("narrator", "Son ayak sesi de kesiliyor. Deidara parmaklarının arasında küçük bir kil kuş çeviriyor.", "The last footsteps cease. Deidara turns a small clay bird between his fingers."),
            ("rec_deidara", "Sonunda sessizlik. Şimdi doğru yerde kullanmak lazım, hm.", "Quiet at last. Now it needs to be used properly, hm."),
        ],
        ask=[
            ("rec_deidara", "Bir an parlayıp yok olan bir eserden geriye ne kalır sence?", "What do you think remains of a work that flashes once and vanishes?"),
        ],
        right=[
            ("\"O anı görenin unutamadığı şey. Duvarın ayakta kalması gerekmiyor.\"", "\"Something the witness cannot forget. The wall does not need to remain standing.\""),
            ("\"Bekleyiş. Herkes o tek anın geleceğini bilir; geldiğinde yine de hazırlıksızdır.\"", "\"Anticipation. Everyone knows that one moment is coming; it still catches them unprepared.\""),
        ],
        wrong=(
            "\"Onu kalıcı bir esere dönüştürürsek gücünü gelecek kuşaklar da anlayabilir.\"",
            "\"If we turn it into a lasting work, future generations can understand its power too.\"",
        ),
        yes=[
            ("rec_deidara", "Hm! Demek bakmayı biliyorsun. Geliyorum. Gösterimin zamanını ben seçerim.", "Hm! So you know how to look. I am coming. I choose when my show begins."),
            ("whisper", 'Patlasın, yansın, yok olsun. Annemin evine de böyle bakmıştın, değil mi?', "Let it blow, burn, vanish. That's how you looked at Mother's house too, isn't it?"),
        ],
        no=[
            ("rec_deidara", "Kalıcı mı? Beni taş yontmaya mı çağırdın? Başka usta bul, un.", "Lasting? Did you come to ask me to carve stone? Find another artist, un."),
            ("narrator", "Kil kuş avucunda kayboluyor. Deidara uçurum yoluna dönüyor.", "The clay bird disappears into his palm. Deidara turns towards the cliff path."),
        ],
    ),
    "sasori": dict(
        start=[
            ("narrator", "Eski kervan durağında geceleri ahşap tıkırtıları duyuluyormuş. Sasori'yi kapısız bir odada buluyorsun.", "They say wooden clicks come from the old caravan stop at night. You find Sasori in a room without a door."),
        ],
        meet=[
            ("narrator", "Tezgâhtaki parçalar boylarına göre dizilmiş. Sasori başını kaldırmıyor.", "Parts lie sorted by size on the bench. Sasori does not look up."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Kuklalarını yanımda istiyorum.", "I am forming an organisation against the five villages. I want your puppets beside me."),
            ("rec_sasori", "Konuşurken bir eklemi tamamlayabilirdim.", "I could have finished a joint while you were talking."),
            ("rec_sasori", "İki elmas, on iki ip getir. Yeni kukla parçasını tamamlayayım. Sonra seni dinlerim.", "Bring two diamonds and twelve strings. Let me finish this puppet part. Then I will listen."),
        ],
        task=("Sasori'ye 2 elmas ve 12 ip ver.", "Give Sasori 2 diamonds and 12 strings."),
        done=[
            ("narrator", "İpleri sayıyor. Son düğümü çektiğinde odada tek bir tık duyuluyor.", "He counts the strings. A single click sounds as he tightens the last knot."),
            ("rec_sasori", "Eksik yok.", "Nothing missing."),
        ],
        ask=[
            ("rec_sasori", "Birlikte çalışırsak işimi senin kararsızlığın yüzünden bekletecek miyim?", "If we work together, will your indecision keep my work waiting?"),
        ],
        right=[
            ("\"Hazır olmayan bir iş için seni çağırmam. Verdiğim saat geldiğinde orada olurum.\"", "\"I will not summon you for work that is not ready. I will be there at the agreed time.\""),
            ("\"Söz vermeden önce hesaplarım. Verdikten sonra şartlarını değiştirmem.\"", "\"I calculate before I make a promise. Once made, I do not change its terms.\""),
        ],
        wrong=(
            "\"Savaşta son ana kadar seçenekleri açık tutarım. Gerektiğinde hazırlıkların bekleyebilir.\"",
            "\"In war, I keep my options open until the last moment. Your preparations may have to wait.\"",
        ),
        yes=[
            ("rec_sasori", "Öyleyse anlaştık. İlk toplantıya geç kalma.", "Then we have an agreement. Do not be late to the first meeting."),
            ("whisper", 'Ölüleri kukla yapan bir adam. Benimle de böyle oynadın, baba. İplerimi sen kestin.', 'A man who makes puppets of the dead. You played with me the same way, Dad. You cut my strings.'),
        ],
        no=[
            ("rec_sasori", "Ben senin karar vermeni beklemek için çalışmam.", "I do not work to wait for you to make up your mind."),
            ("narrator", "Parçalarını topluyor. Sana ayırdığı süre bitmiş.", "He packs his parts. The time he allotted you is over."),
        ],
    ),
    "hidan": dict(
        start=[
            ("narrator", "Terk edilmiş yol tapınağında biri yüksek sesle söyleniyor. Hidan'ın tırpanı kapı eşiğine dayanmış.", "Someone is complaining loudly in an abandoned roadside shrine. Hidan's scythe rests against the threshold."),
        ],
        meet=[
            ("rec_hidan", "Dua ederken mi buldun beni? Şu lanet yolda bir dakika huzur yok.", "Caught me praying? Not a minute of peace on this damn road."),
            ("you", "Beş köye savaş açacağım. Benimle gelmeni istiyorum.", "I will wage war on the five villages. I want you with me."),
            ("rec_hidan", "Büyük konuşuyorsun. Şu aşağıdaki üç haydut bile ayini bölüp duruyor.", "Big words. Those three bandits down there keep interrupting the rite."),
            ("rec_hidan", "Önce onları yen. Jashin'e kurban olacaklar; ayini bana bırak.", "Defeat them first. They will be offerings to Jashin; leave the rite to me."),
        ],
        task=("Jashin'e kurban için 3 haydudu yen.", "Defeat 3 bandits as offerings to Jashin."),
        done=[
            ("narrator", "Tapınaktan bir süre ses gelmiyor. Hidan geri döndüğünde tırpanını omzuna koyuyor.", "The shrine falls quiet for a while. When Hidan returns, he rests his scythe on his shoulder."),
            ("rec_hidan", "Bitti. Şimdi şu savaşını anlat.", "Done. Now tell me about this war."),
        ],
        ask=[
            ("rec_hidan", "Emrinle Jashin'in buyruğu çakışırsa ne olacak?", "What happens if your order clashes with Jashin's command?"),
        ],
        right=[
            ("\"İbadetinin zamanını planımıza baştan koyarız. Sonradan yasak çıkarmam.\"", "\"We make time for your worship in the plan from the start. I will not ban it later.\""),
            ("\"Benden senin inancına hükmetmemi bekleme. İşbirliği için geldim.\"", "\"Do not expect me to rule over your faith. I came to work with you.\""),
        ],
        wrong=(
            "\"Ayinlerin sürer; ama ordunun önünde bunlara yalnız gelenek demeni isterim.\"",
            "\"Your rites can continue, but before the army I would ask you to call them merely tradition.\"",
        ),
        yes=[
            ("rec_hidan", "Hah! En azından vaaz vermiyorsun. Varım. Ayinde acele ettirirsen de papaz oluruz.", "Hah! At least you are not preaching. I am in. Rush my rites and we will have a damn problem."),
            ("whisper", 'Tanrısı için öldürüyor. Sen kimin için öldürdün? Benim için mi? Yalancı.', 'He kills for his god. Who did you kill for? For me? Liar.'),
        ],
        no=[
            ("rec_hidan", "Gelenekmiş. Tanrımı saklayıp sancağını mı taşıyacağım? Hadi oradan.", "Tradition, huh. Hide my god and carry your banner? Get lost."),
            ("narrator", "Tırpanını alıp tapınağın arka yolundan gidiyor.", "He takes his scythe and leaves by the path behind the shrine."),
        ],
    ),
    "kakuzu": dict(
        start=[
            ("narrator", "Eski gümrük binasında hâlâ hesap tutuluyor. Kakuzu, boş gişenin ardında altın tartıyor.", "Accounts are still kept in the old customs house. Kakuzu weighs gold behind an empty counter."),
        ],
        meet=[
            ("rec_kakuzu", "Bir işin yoksa kapıyı kapat.", "Close the door if you have no business."),
            ("you", "Beş köye savaş açacak bir teşkilat kuruyorum. Hizmetinin bedelini konuşmaya geldim.", "I am forming an organisation to wage war on the five villages. I came to discuss your fee."),
            ("narrator", "Terazinin kefesi duruyor. Kakuzu ilk kez yüzüne bakıyor.", "The scale settles. Kakuzu looks at your face for the first time."),
            ("rec_kakuzu", "Yirmi dört altın külçe. Peşin. Ondan önce konuşacak bir şey yok.", "Twenty-four gold ingots. Up front. Nothing to discuss before that."),
        ],
        task=("Kakuzu'ya peşin 24 altın külçe ver.", "Pay Kakuzu 24 gold ingots up front."),
        done=[
            ("narrator", "Her külçeyi ayrı tartıyor. Sonuncuyu kaldırınca terazi hafifçe çınlıyor.", "He weighs each ingot separately. The scale rings softly as he removes the last."),
            ("rec_kakuzu", "İlk ödeme tamam.", "First payment received."),
        ],
        ask=[
            ("rec_kakuzu", "Savaş uzarsa sonraki işlerin ücretini nasıl ödeyeceksin?", "If the war drags on, how will you pay for further work?"),
        ],
        right=[
            ("\"Her işin ücretini başlamadan ayırırım. Hazır olmayan işi sana vermem.\"", "\"I set aside each fee before the job begins. I will not assign work I cannot fund.\""),
            ("\"İşleri ayrı anlaşırız. Altın eline geçmeden yeni göreve çıkmanı istemem.\"", "\"We agree on each job separately. I will not ask you to start another before you have the gold.\""),
        ],
        wrong=(
            "\"Savaş uzarsa ödemeyi fethedilen köylerin hazinesinden pay olarak sürdürürüz.\"",
            "\"If the war drags on, we continue payment through a share of the conquered villages' treasuries.\"",
        ),
        yes=[
            ("rec_kakuzu", "Kabul. Hesabı düzgün tut. Ben tutarım.", "Accepted. Keep accurate accounts. I will."),
            ("whisper", 'Parayla aldın onu. Beni kurtarmak için tek kuruş harcamadın.', 'You bought him with gold. You never spent a single coin to save me.'),
        ],
        no=[
            ("rec_kakuzu", "Henüz senin olmayan altını teklif ediyorsun. Anlaşma yok.", "You are offering gold you do not own yet. No deal."),
            ("narrator", "Defterini kapatıp yan kapıdan çıkıyor.", "He closes his ledger and leaves through the side door."),
        ],
    ),
    "pain": dict(
        start=[
            ("narrator", "Kızıl Ova'ya giden eski yolun başında siyah pelerinli birini görüyorsun. Pain, kırık yön levhasını inceliyor.", "You see a figure in a black cloak at the old road to the Red Plain. Pain studies the broken signpost."),
        ],
        meet=[
            ("you", "Beş köye savaş açacağım. Gücünü teşkilatıma katmanı istiyorum.", "I will wage war on the five villages. I want your strength in my organisation."),
            ("rec_pain", "Savaşın adını söylemek kolaydır. Bıraktığı yere gitmek daha zordur.", "It is easy to name war. Harder to visit what it leaves behind."),
            ("narrator", "Rüzgâr levhayı sallıyor. Pain gözlerini senden ayırmıyor.", "The wind shakes the sign. Pain keeps his eyes on you."),
            ("rec_pain", "Beni Kızıl Ova'ya götür. Eski savaşın izlerini kendi gözlerimle göreceğim.", "Take me to the Red Plain. I will see the old war's traces for myself."),
        ],
        task=("Pain'e Kızıl Ova'ya kadar eşlik et.", "Escort Pain to the Red Plain."),
        done=[
            ("narrator", "Pain çökmüş siperin önünde duruyor. Savaş biteli bir yıl olmuş; toprak hâlâ boş.", "Pain stops before a collapsed trench. The war ended a year ago; the land is still empty."),
            ("rec_pain", "Beş yıl. Sonunda yaşayan her on kişiden yalnız biri kaldı. Ve buna barış diyorlar.", "Five years. In the end, only one person in ten remained alive. And they call this peace."),
        ],
        ask=[
            ("rec_pain", "Senin açacağın savaşın sonunda acı neye hizmet edecek?", "What purpose will pain serve at the end of your war?"),
        ],
        right=[
            ("\"Köyler savaşın bedelini unutmamalı. Yeniden başlamaktan korkacak kadar hatırlamalılar.\"", "\"The villages must not forget war's cost. They must remember it well enough to fear starting again.\""),
            ("\"Bu düzeni yıkarken yerini alacak barışı da kurmalıyız. Acı tek başına yeterli değil.\"", "\"As we destroy this order, we must build the peace that replaces it. Pain alone is not enough.\""),
        ],
        wrong=(
            "\"Sonrasının barışını kazananlar düşünsün. Benim işim beş köyün yenildiği yerde biter.\"",
            "\"Let the victors consider the peace afterwards. My task ends when the five villages fall.\"",
        ),
        yes=[
            ("rec_pain", "Öyleyse acının sonucundan kaçmayacaksın. Teşkilatına katılacağım.", "Then you will not evade the consequences of pain. I will join your organisation."),
            ("whisper", 'Acıdan barış doğar diyor. Benim acımdan ne doğdu, baba? Beş köyün mezarı.', 'He says peace is born of pain. What was born of mine, Dad? The graves of five villages.'),
        ],
        no=[
            ("rec_pain", "Bir son arıyorsun. Ardında kalacak dünyayı düşünmüyorsun.", "You seek an ending. You give no thought to the world left behind."),
            ("narrator", "Pain siperden uzaklaşıyor. Adımları boş ovada uzun süre duyuluyor.", "Pain walks away from the trench. His footsteps carry across the empty plain."),
        ],
    ),
    "konan": dict(
        start=[
            ("narrator", "Eski taş köprünün altında Konan'ı buluyorsun. Dizlerinin üzerinde katlanmış beyaz kâğıtlar var.", "You find Konan beneath the old stone bridge. Folded white paper rests on her knees."),
        ],
        meet=[
            ("narrator", "Bir çiçeğin son kıvrımını düzeltiyor. Su, köprünün kırık ayağına vuruyor.", "She adjusts a flower's final fold. Water laps against the bridge's broken support."),
            ("you", "Beş köye karşı savaşacak bir teşkilat kuruyorum. Sana da geldim.", "I am forming an organisation to fight the five villages. I came to ask you, too."),
            ("rec_konan", "Cevabımı kendim veririm. Ama önce bitireceğim bir iş var.", "I will give my own answer. But first I have something to finish."),
            ("rec_konan", "Beni toplu mezara götür. Bu çiçekleri oraya bırakacağım.", "Take me to the mass grave. I will leave these flowers there."),
        ],
        task=("Konan'a toplu mezara kadar eşlik et.", "Escort Konan to the mass grave."),
        done=[
            ("narrator", "Konan çiçekleri taşların arasına yerleştiriyor. Rüzgâr birini eğiyor; eğilip düzeltiyor.", "Konan places the flowers between the stones. The wind bends one; she stoops to straighten it."),
            ("whisper", "Çiçek. Annemin en sevdiği. Onları da sen kuruttun, baba.", "Flowers. Mother's favourite. You let those wither too, Dad."),
        ],
        ask=[
            ("rec_konan", "Pain'le yolun ayrılırsa onun barış umuduna ne yapacaksın?", "If your path diverges from Pain's, what will you do with his hope for peace?"),
        ],
        right=[
            ("\"Onunla konuşurum. Anlaşmazlığımızı tehdide çevirmem.\"", "\"I will speak with him. I will not turn our disagreement into a threat.\""),
            ("\"O umudu taşıyan tek kişi o olmayacak. Savaş kararlarımızı onunla da tartacağız.\"", "\"He will not be the only one carrying that hope. We will measure our decisions in war against it too.\""),
        ],
        wrong=(
            "\"Teşkilatta tek bir ses olur. Pain'in barışı da benim savaşımın içinde bir adım olarak kalır.\"",
            "\"A single command is essential. If Pain wants peace, he must accept that I may force him into line.\"",
        ),
        yes=[
            ("rec_konan", "Çiçeklerin yanına yenilerini koymak istemiyorum. Bunun için seninle geleceğim.", "I do not want to place more flowers beside these. For that, I will come with you."),
            ("whisper", 'Bir mezara kağıt çiçek bıraktı. Sen benim mezarıma hiçbir şey bırakmadın. Bir mezarım bile yok.', "She left a paper flower on a grave. You left nothing on mine. I don't even have a grave."),
        ],
        no=[
            ("rec_konan", "Barış umudunu itaat sınavına çevirdin. Sana katılmayacağım.", "You turned hope for peace into a test of obedience. I will not join you."),
            ("narrator", "Mezarlardan ayrılıyor. Son çiçeği rüzgâra karşı ayakta kalıyor.", "She leaves the graves. Her last flower stands against the wind."),
        ],
    ),
    "obito": dict(
        start=[
            ("narrator", "Yıkık gözetleme kulesinin duvarında yeni bir kunai izi var. Maskeli adamın geceleri oraya geldiği söyleniyor.", "A fresh kunai mark scars the ruined watchtower wall. They say a masked man visits at night."),
        ],
        meet=[
            ("narrator", "Obito'yu kulenin gölgesinde buluyorsun. Yüzündeki maskeye ışık vurmuyor.", "You find Obito in the tower's shadow. No light reaches his mask."),
            ("you", "Beş köye savaş açacağım. Yanımda duracak insanlar arıyorum.", "I will wage war on the five villages. I am looking for people to stand beside me."),
            ("rec_obito", "Bir ordudan söz ediyorsun. Sesinse boş bir odaya ait.", "You speak of an army. But your voice belongs in an empty room."),
            ("rec_obito", "Gece burada buluşalım. Kaybettiğin birini anlat. Savaşını sonra konuşuruz.", "Meet me here at night. Tell me about someone you lost. We will discuss your war afterwards."),
        ],
        task=("Gece Obito'yla buluş; kaybettiğin birini anlat.", "Meet Obito at night; speak of someone you lost."),
        done=[
            ("narrator", "Gece, kulenin dibinde yan yana duruyorsunuz. Aranızda uzun bir sessizlik var.", "At night, you stand beside each other below the tower. A long silence lies between you."),
            ("you", "Kızımın adı Akari'ydi. Öldü. Bazen anlatacak bir şey bulup ona dönüyorum. Sonra hatırlıyorum.", "My daughter's name was Akari. She died. Sometimes I find something to tell her and turn towards her. Then I remember."),
            ("rec_obito", "O dönüşü biliyorum.", "I know that turn."),
        ],
        ask=[
            ("rec_obito", "Yanında olmayan biri için yürümeye devam etmek... Sence bundan vazgeçmek gerekir mi?", "To keep walking for someone no longer beside you... Do you think one should give that up?"),
        ],
        right=[
            ("\"Onu unutursam hafifleyeceğimi sanmıyorum. Yokluğu da benimle gelecek.\"", "\"I do not think forgetting her would make me lighter. Her absence will come with me.\""),
            ("\"Vazgeç diyemem. Bazı sabahlar kalkmamı sağlayan tek şey onun hatırası.\"", "\"I cannot tell you to give that up. Some mornings, her memory is the only thing that gets me up.\""),
        ],
        wrong=(
            "\"Ölüler için yürümeyi bırakmalıyız. Yeni bir amaç bulursak geçmiş sonunda susar.\"",
            "\"We must stop walking for the dead. If we find a new purpose, the past will eventually fall silent.\"",
        ),
        yes=[
            ("rec_obito", "Öyleyse kaybını kapıda bırakmanı istemeyeceğim. Ben de seninle yürüyeceğim.", "Then I will not ask you to leave your loss at the door. I will walk with you."),
            ("whisper", 'Kaybettiği biri için dünyayı yakmak isteyen bir adam daha. Ama ben kayıp değildim, baba. Ben bekliyordum.', "Another man who wants to burn the world for someone he lost. But I wasn't lost, Dad. I was waiting."),
        ],
        no=[
            ("rec_obito", "Susmasını istiyorsun. Ben hâlâ duymak istiyorum.", "You want it to fall silent. I still want to hear it."),
            ("narrator", "Obito kulenin öte yanına geçiyor. Peşinden gittiğinde yol boş.", "Obito passes behind the tower. When you follow, the path is empty."),
        ],
    ),
    "zetsu": dict(
        start=[
            ("narrator", "Bataklık yolunda bir not buluyorsun: 'Konuşacak yer: içi oyuk ağaç.' Zetsu orada bekliyor.", "You find a note on the marsh road: 'A place to talk: the hollow tree.' Zetsu waits there."),
        ],
        meet=[
            ("rec_zetsu", "Bizi aramak için epey iz bıraktın.", "You left quite a trail looking for us."),
            ("you", "Beş köye savaş açacağım. Topladığın bilgiye ihtiyacım var.", "I will wage war on the five villages. I need the information you gather."),
            ("rec_zetsu", "İhtiyaç bir alışverişin yarısıdır.", "Need is half a transaction."),
            ("rec_zetsu", "Bir yazı kitabı getir. İçine bildiğin bir sırrı yaz. Tuz Adası hakkında olabilir.", "Bring a writing book. Put a secret you know inside it. Perhaps something about Salt Island."),
        ],
        task=("Zetsu'ya bir sır yazdığın 1 yazı kitabı ver.", "Give Zetsu 1 writing book containing a secret."),
        done=[
            ("narrator", "Tuz Adası'nın son hücresindeki kaydı yazıyorsun: 'Denek 14. Yenilenme durdu.' Kendi adını yazmıyorsun.", "You write the record from Salt Island's last cell: 'Subject 14. Regeneration stopped.' You leave your own name out."),
            ("rec_zetsu", "Kısa. Ama doğru kapıyı açabilir.", "Brief. But it might open the right door."),
        ],
        ask=[
            ("rec_zetsu", "Sırların bizde, haberler bizde. Bu alışverişi nasıl sürdüreceğiz?", "Your secrets reach us; news reaches us. How do we keep this exchange going?"),
        ],
        right=[
            ("\"Her bilginin karşılığını ayrı konuşuruz. İşine yarayanı getirir, ihtiyacım olanı isterim.\"", "\"We negotiate each piece separately. I bring what you can use and ask for what I need.\""),
            ("\"Bana doğrulayabileceğim bir haber ver. Ben de sana doğrulayabileceğin bir sır getireyim.\"", "\"Give me news I can verify. I will bring you a secret you can verify in return.\""),
        ],
        wrong=(
            "\"Bilgiyi tek elde toplamak daha güvenli. Bundan sonra sırlarımı tutarım; haberlerini altınla alırım.\"",
            "\"Keeping information in one place is safer. From now on, I keep my secrets and buy your news with gold.\"",
        ),
        yes=[
            ("rec_zetsu", "Güzel. Biz de teşkilatında oluruz. Kitabın devamını merak ediyoruz.", "Good. We will join your organisation. We are curious about the book's next pages."),
            ("whisper", 'Ona bir sır verdin. Bana hiç vermedin. Neden gelmediğini bile söylemedin.', "You gave him a secret. You never gave me one. You never even told me why you didn't come."),
        ],
        no=[
            ("rec_zetsu", "Sen kapını kapatırken bizimkini açık istiyorsun. Alışveriş bitti.", "You want our door open while you close yours. The exchange is over."),
            ("narrator", "Zetsu ağacın arkasına çekiliyor. Bataklıkta yeniden yalnızsın.", "Zetsu withdraws behind the tree. You are alone in the marsh again."),
        ],
    ),
    "orochimaru": dict(
        start=[
            ("narrator", "Eski şifahanenin bodrumunda ışık var. Orochimaru'yu boş şişelerle dolu bir rafın önünde buluyorsun.", "Light shines from the old infirmary's cellar. You find Orochimaru before a shelf of empty bottles."),
        ],
        meet=[
            ("you", "Beş köye savaş açacağım. Bilgini teşkilatımda istiyorum.", "I will wage war on the five villages. I want your knowledge in my organisation."),
            ("rec_orochimaru", "Benim bilgimi isteyenler genellikle sorularımı sevmez.", "People who want my knowledge rarely like my questions."),
            ("you", "Tuz Adası'ndaki Numune 14 deneyi hakkında konuşacağım.", "I will speak about the Sample 14 experiment on Salt Island."),
            ("rec_orochimaru", "Öyleyse on dört cam şişe getir. Yeni çalışma için gerekiyor. Sonra Numune 14'ü konuşuruz.", "Then bring fourteen glass bottles. I need them for new work. Afterwards, we will discuss Sample 14."),
        ],
        task=("Numune 14 görüşmesi için Orochimaru'ya 14 cam şişe ver.", "Give Orochimaru 14 glass bottles for the Sample 14 discussion."),
        done=[
            ("narrator", "Şişeleri rafa diziyorsun. Camın cama değen sesi boğazını sıkıyor.", "You line the bottles on the shelf. The sound of glass touching glass tightens your throat."),
            ("you", "Son hücredeki kayıtta Denek 14'ün yenilenmesinin durduğu yazıyordu.", "The record in the last cell said Subject 14's regeneration had stopped."),
            ("rec_orochimaru", "Bir sonucun başarısız olması, sorunun değersiz olduğu anlamına gelmez.", "A failed result does not make the question worthless."),
        ],
        ask=[
            ("rec_orochimaru", "Köylerin yasakladığı bir bilgi savaşını kazandırırsa araştırmayı sürdürmeme izin verecek misin?", "If knowledge forbidden by the villages wins your war, will you let me continue researching it?"),
        ],
        right=[
            ("\"Sonuçlarını benimle paylaşırsan çalışmana yer ve malzeme sağlarım.\"", "\"If you share your findings with me, I will provide space and materials for your work.\""),
            ("\"Bir bilginin yasaklanmış olması bana yetmez. Ne bulduğunu görmek isterim.\"", "\"Knowledge being forbidden is not enough reason for me to reject it. I want to see what you have found.\""),
        ],
        wrong=(
            "\"Savaşı kazandıracak kadarını kullanırız. Sonra bu deneyleri kapatır, kayıtları mühürleriz.\"",
            "\"We use enough to win the war. Afterwards, we close these experiments and seal the records.\"",
        ),
        yes=[
            ("rec_orochimaru", "Merakını korkundan uzun tutabilirsen anlaşırız. Katılıyorum.", "If your curiosity outlasts your fear, we will get along. I accept."),
            ("whisper", 'Denek 14. Annemin numarası. Şimdi böyle şeyler yapan adamla aynı masadasın. Utanmıyor musun?', "Subject 14. Mother's number. Now you sit at the same table as a man who does such things. Have you no shame?"),
        ],
        no=[
            ("rec_orochimaru", "Anahtarı kullanıp ardından kilidi kırmak istiyorsun. Kendime başka bir çalışma yeri bulurum.", "You want to use the key, then break the lock. I will find somewhere else to work."),
            ("narrator", "Bir şişeyi yanına alıp arka koridora gidiyor.", "He takes a bottle and leaves through the rear passage."),
        ],
    ),
    "kabuto": dict(
        start=[
            ("narrator", "Ormandaki laboratuvarın kapısı içeriden kırılmış. Kabuto, eşikte düşmüş bir gözlük camını inceliyor.", "The forest laboratory's door has been broken from inside. Kabuto examines a fallen spectacle lens at the threshold."),
        ],
        meet=[
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Seninle çalışmak istiyorum.", "I am forming an organisation against the five villages. I want to work with you."),
            ("rec_kabuto", "Benimle mi? İnsanlar genellikle başka bir ismi arayarak gelir.", "With me? People usually arrive looking for another name."),
            ("narrator", "Gözlüğünü düzeltiyor. Koridordan devrilmiş bir sandalyenin sesi geliyor.", "He adjusts his glasses. An overturned chair scrapes in the corridor."),
            ("rec_kabuto", "Önce laboratuvardan kaçan üç deneği yen. Silahlandılar; şimdi orman yolunda haydutluk yapıyorlar.", "First, defeat the three subjects who escaped the laboratory. They armed themselves and now prey on the forest road."),
        ],
        task=("Laboratuvardan kaçıp haydutluğa başlayan 3 deneği yen.", "Defeat the 3 escaped laboratory subjects turned bandits."),
        done=[
            ("narrator", "Kabuto kapıdaki hasarı defterine yazıyor. Sonra kalemini kapatıyor.", "Kabuto notes the damage to the door in his book. Then he puts his pen away."),
            ("rec_kabuto", "Bu iş bitti. Şimdi bana yaptığın teklife dönelim.", "That is finished. Now, back to your offer to me."),
        ],
        ask=[
            ("rec_kabuto", "Teşkilatında benim yerim ne olacak?", "What place would I have in your organisation?"),
        ],
        right=[
            ("\"Bilgine göre karar vereceksin. Senden kendi değerlendirmeni isteyeceğim.\"", "\"You will make decisions using your knowledge. I will ask for your own assessment.\""),
            ("\"Hekimliğin ve topladığın bilgiler için sana geldim. Bunların hesabını seninle konuşurum.\"", "\"I came for your medical skills and the intelligence you gather. I will discuss that work with you.\""),
        ],
        wrong=(
            "\"Araştırma kararlarında son sözü yine Orochimaru'ya bırakırsın. Böylesi senin için de daha güvenli.\"",
            "\"You would be most useful running things as Orochimaru's shadow. You can continue in the role you know.\"",
        ),
        yes=[
            ("rec_kabuto", "O hâlde cevabım da bana ait olsun. Katılıyorum.", "Then let the answer be mine as well. I accept."),
            ("whisper", 'Kendini başkasının gölgesinde bulmuş biri. Ben de senin gölgende öldüm.', "Someone who found himself in another's shadow. I died in yours."),
        ],
        no=[
            ("rec_kabuto", "İsmimi sormana bile gerek yokmuş. Aradığın kişi ben değilim.", "You need not even have asked my name. I am not the person you are looking for."),
            ("narrator", "Defterini alıp orman yoluna çıkıyor.", "He takes his notebook and leaves for the forest road."),
        ],
    ),
    "madara": dict(
        start=[
            ("narrator", "Teşkilatına en az altı ninja katıldı. Şimdi kırık taş kemerin dibinde Madara'yı buluyorsun.", "At least six ninja have joined your organisation. Now you find Madara beneath a broken stone arch."),
        ],
        meet=[
            ("rec_madara", "Altı kişi toplamakla ordu kurduğunu mu sandın?", "Did gathering six people make you think you had built an army?"),
            ("you", "Beş köye savaş açacağım. Gücünü benimkiyle birleştirmeye geldim.", "I will wage war on the five villages. I came to unite your strength with mine."),
            ("narrator", "Madara ayağa kalkıyor. Elini silahına götürmeni bekliyor.", "Madara rises. He waits for your hand to reach your weapon."),
            ("rec_madara", "Önce beni canımın yarısına kadar zorla. Sonra bu sözün ağırlığını tartarız.", "First, force me down to half my strength. Then we will weigh those words."),
        ],
        task=("Düelloda Madara'nın canını yarıya indir.", "Reduce Madara to half health in a duel."),
        done=[
            ("narrator", "Madara elini kaldırıyor. Duruyorsun. Kendi nefesin dışında bir ses duymuyorsun.", "Madara raises his hand. You stop. You hear nothing but your own breathing."),
            ("rec_madara", "Yeter. En azından sözünün arkasında duracak gücün var.", "Enough. At least you have the strength to stand behind your words."),
        ],
        ask=[
            ("rec_madara", "Köyler barış imzaladı. Sen hâlâ savaş istiyorsun. Kâğıtların bitiremediği şey nedir?", "The villages signed peace. You still want war. What could their papers not end?"),
        ],
        right=[
            ("\"Güç mücadelesi. Kâğıt imzalandı, onu doğuran düzen yerinde kaldı.\"", "\"The struggle for power. Papers were signed; the order that produced it remained.\""),
            ("\"İnsanların korkusu ve hırsı. Bunlar dururken savaşsız bir dünya vaat edemem.\"", "\"Human fear and ambition. While those remain, I cannot promise a world without war.\""),
        ],
        wrong=(
            "\"Senin adın yeter. Yardımını esirgeme; o zaman savaşmadan diz çökmelerini sağlayabiliriz.\"",
            "\"Your name will be enough. Do not deny me your help; then we can make them kneel without a fight.\"",
        ),
        yes=[
            ("rec_madara", "Gördüğünü söyleyebiliyorsun. Geleceğim. Sancağının altında eğileceğimi sanma.", "You can say what you see. I will come. Do not imagine I will bow beneath your banner."),
            ("whisper", 'En büyüğünü de buldun. Tebrikler, baba. Annem senin yüzünden öldü, şimdi dünya da ölecek.', 'You found the greatest of them too. Congratulations, Dad. Mother died because of you; now the world will too.'),
        ],
        no=[
            ("rec_madara", "Beni çağırmadın. Arkasına saklanacağın bir isim aradın.", "You did not summon me. You sought a name to hide behind."),
            ("narrator", "Madara kemerin ötesine yürüyor. Yolundan çekiliyorsun.", "Madara walks beyond the arch. You step out of his way."),
        ],
    ),
    "zabuza": dict(
        start=[
            ("narrator", "Bataklık geçidinde dört ayrı ayak izi aynı yöne gidiyor. Zabuza, ilerideki yıkık kulübede.", "Four sets of footprints follow the same direction through the marsh crossing. Zabuza is in the ruined hut ahead."),
        ],
        meet=[
            ("rec_zabuza", "İz sürmeyi biliyorsun. İz bırakmamayı da biliyor musun?", "You know how to follow tracks. Do you know how to leave none?"),
            ("you", "Beş köye savaş açacak bir teşkilat kuruyorum. Kılıcını kiralamaya geldim.", "I am forming an organisation to wage war on the five villages. I came to hire your sword."),
            ("narrator", "Zabuza kapı aralığından geçidi izliyor. Elini kabzadan çekmiyor.", "Zabuza watches the crossing through the doorway. His hand stays on the hilt."),
            ("rec_zabuza", "Önce peşimdeki dört Sis av ninjasını yen. Pazarlığı rahat yapalım.", "First, defeat the four Mist hunter-nin pursuing me. Then we can bargain in peace."),
        ],
        task=("Zabuza'nın peşindeki 4 Sis av ninjasını yen.", "Defeat the 4 Mist hunter-nin pursuing Zabuza."),
        done=[
            ("narrator", "Geçit sessiz. Zabuza dışarı çıkıp kılıcını omzuna alıyor.", "The crossing is quiet. Zabuza steps outside and shoulders his sword."),
            ("rec_zabuza", "İş çıkarabiliyorsun. Şartlarını söyle.", "You can get things done. State your terms."),
        ],
        ask=[
            ("rec_zabuza", "Haku'yu da kendi başına çağıracaksan ona nasıl bir yer ayıracaksın?", "If you approach Haku separately, what place will you offer him?"),
        ],
        right=[
            ("\"Şartlarını onunla konuşurum. Senin anlaşmanın bedeline onu katmam.\"", "\"I will discuss his terms with him. I will not include him in the price of your agreement.\""),
            ("\"Becerisine göre görev verir, fikrini kendisinden sorarım. Senin kılıcın için de ayrı pazarlık ederiz.\"", "\"I will assign work to suit his skills and ask him for his own judgment. We will bargain for your sword separately.\""),
        ],
        wrong=(
            "\"İkinizi tek anlaşmada sayarım. Haku'yu senin en iyi kullandığın araç olarak yanında tutarım.\"",
            "\"I would count you both under one agreement. I would keep Haku beside you as the tool you use best.\"",
        ),
        yes=[
            ("rec_zabuza", "Güzel. Kılıcımın bedelini konuşuruz. Şimdilik yanında yürüyeceğim.", "Good. We will discuss my sword's price. For now, I will walk with you."),
            ("whisper", "Onu Haku'yla birlikte düşün. O bir çocuğu yanında tuttu. Sen kendi kızını bıraktın.", 'Think of him with Haku. He kept a child by his side. You left your own daughter.'),
        ],
        no=[
            ("narrator", "Zabuza'nın eli kabzada sıkılıyor. Bir an konuşmuyor.", "Zabuza's grip tightens on the hilt. For a moment, he says nothing."),
            ("rec_zabuza", "Anlaşma yok. Yolumdan çekil.", "No deal. Out of my way."),
        ],
    ),
    "haku": dict(
        start=[
            ("narrator", "Nehir kıyısındaki boş değirmenden alçak bir ses geliyor. Haku, yaralı bir yabancının yanında diz çökmüş.", "A quiet voice comes from the empty riverside mill. Haku kneels beside an injured stranger."),
        ],
        meet=[
            ("narrator", "Haku sargıyı düzeltiyor. Değirmenin çarkı her dönüşte gıcırdıyor.", "Haku adjusts the bandage. The mill wheel creaks with every turn."),
            ("you", "Beş köye karşı savaşacak bir teşkilat kuruyorum. Sana bir teklifim var.", "I am forming an organisation to fight the five villages. I have an offer for you."),
            ("rec_haku", "Dinlerim. Ama bu insanın önce yemek yemesi gerekiyor.", "I will listen. But this person needs food first."),
            ("rec_haku", "Sekiz ekmek getirir misin? Yoluna devam edebileceği zamana kadar yeter.", "Would you bring eight loaves of bread? That should last until they can travel again."),
        ],
        task=("Yaralı yabancı için Haku'ya 8 ekmek ver.", "Give Haku 8 bread for the injured stranger."),
        done=[
            ("narrator", "Haku bir ekmeği bölüp yabancının eline bırakıyor. Kalanları kuru bir beze sarıyor.", "Haku breaks a loaf and places it in the stranger's hand. The rest go into a dry cloth."),
            ("rec_haku", "Teşekkür ederim. Şimdi konuşabiliriz.", "Thank you. We can talk now."),
        ],
        ask=[
            ("rec_haku", "Birini korumak için senin emrine karşı çıkarsam beni nasıl değerlendirirsin?", "If I defy your order to protect someone, how will you judge me?"),
        ],
        right=[
            ("\"Kimi koruduğunu ve nedenini dinlerim. Sana ihtiyacım varsa kararını da duymalıyım.\"", "\"I will listen to whom you are protecting and why. If I need you, I must hear your judgment too.\""),
            ("\"Korunacak birini seçmeni zayıflık saymam. Görevini bunu bilerek planlarım.\"", "\"I will not call choosing someone to protect a weakness. I will plan your work knowing that.\""),
        ],
        wrong=(
            "\"Savaşta merhamete yer yok. Yanımda olacaksan onu kapıda bırakman gerekecek.\"",
            "\"Your compassion weakens you. Follow my orders and you will overcome that failing in time.\"",
        ),
        yes=[
            ("rec_haku", "Öyleyse korumak için de yer var. Sana katılacağım.", "Then there is room to protect, too. I will join you."),
            ("whisper", "Biri ona 'bana lazımsın' dedi diye her şeyini verdi. Ben de sana lazımdım, baba. Gelmedin.", "Someone told him 'I need you' and he gave everything. I needed you too, Dad. You didn't come."),
        ],
        no=[
            ("rec_haku", "Benden vazgeçmemi istediğin şey, dövüşmemin nedeni.", "What you ask me to abandon is the reason I fight."),
            ("narrator", "Yabancının kalkmasına yardım edip değirmenden ayrılıyor.", "Haku helps the stranger stand and leaves the mill."),
        ],
    ),
    "suigetsu": dict(
        start=[
            ("narrator", "Eski su deposundan metal sesi geliyor. Suigetsu, kırık kılıçları yan yana dizmiş.", "Metal rings out from the old reservoir. Suigetsu has laid broken swords side by side."),
        ],
        meet=[
            ("rec_suigetsu", "Elin boşsa iyi haberle gelmiş ol.", "If your hands are empty, you had better have good news."),
            ("you", "Beş köye savaş açacağım. Kılıcınla teşkilatıma katılmanı istiyorum.", "I will wage war on the five villages. I want you and your sword in my organisation."),
            ("rec_suigetsu", "Şu hurdalara bak. Bu teklifi bunlarla mı değerlendireyim?", "Look at this scrap. Am I supposed to consider your offer with these?"),
            ("rec_suigetsu", "Bana bir elmas kılıç getir. Önce düzgün bir ağırlık hissedeyim.", "Bring me a diamond sword. Let me feel some proper weight first."),
        ],
        task=("Suigetsu'ya 1 elmas kılıç ver.", "Give Suigetsu 1 diamond sword."),
        done=[
            ("narrator", "Suigetsu kılıcı tartıp kısa bir hamle yapıyor. Yüzündeki sıkıntı dağılıyor.", "Suigetsu weighs the sword and makes a short cut. The boredom leaves his face."),
            ("rec_suigetsu", "Hah. Şimdi daha iyi duyuyorum.", "Hah. I can hear you better now."),
        ],
        ask=[
            ("rec_suigetsu", "Savaşta iyi bir kılıç bulursam? Hemen teşkilatın kasasına mı kaldıracaksın?", "What if I find a good sword in the war? Straight into the organisation's vault?"),
        ],
        right=[
            ("\"Kılıçları seninle değerlendiririm. Koleksiyonun için baştan pay ayırırız.\"", "\"I will assess the swords with you. We will agree on a share for your collection beforehand.\""),
            ("\"Elinde işe yarayacaksa kasada tutmam. Bulduğun kılıçları denemen için zaman da ayırırız.\"", "\"If it serves a purpose in your hands, I will not lock it away. We will make time for you to try the swords you find.\""),
        ],
        wrong=(
            "\"Her kılıç aynı işi görür. Değerlisini satar, parasıyla hepimize standart silah alırız.\"",
            "\"Every sword does the same job. We sell the valuable ones and buy standard weapons for everyone.\"",
        ),
        yes=[
            ("rec_suigetsu", "İşte bu konuşulur. Varım. İlk kılıcı da vermiş oldun zaten.", "Now that is worth discussing. I am in. You have already supplied the first sword."),
            ("whisper", 'Kılıç, kılıç, kılıç. Bana hiç oyuncak getirmezdin. Hep görev vardı.', 'Swords, swords, swords. You never brought me a toy. There was always a mission.'),
        ],
        no=[
            ("rec_suigetsu", "Aynı işi görüyorsa kendine bir mutfak bıçağı bul. Beni sayma.", "If they all do the same job, find yourself a kitchen knife. Count me out."),
            ("narrator", "Kılıcı omzuna koyup su deposundan çıkıyor.", "He rests the sword on his shoulder and leaves the reservoir."),
        ],
    ),
    "karin": dict(
        start=[
            ("narrator", "Kayalıkların arasındaki sığınakta bir lamba yanıyor. Karin, sen kapıya varmadan başını kaldırıyor.", "A lamp burns in the shelter between the rocks. Karin looks up before you reach the door."),
        ],
        meet=[
            ("rec_karin", "Dur. Oradan da hissediyorum.", "Stop. I can sense you from there."),
            ("you", "Beş köye savaş açacak bir teşkilat kuruyorum. Sana ihtiyacım var.", "I am forming an organisation to wage war on the five villages. I need you."),
            ("rec_karin", "Herkes bir şeye ihtiyaç duyuyor. Çakran ağzından daha çok şey söylüyor.", "Everyone needs something. Your chakra says more than your mouth."),
            ("rec_karin", "Yanıma otur. Bir süre sessiz kal; çakrana bakacağım. Açıklama yapmaya çalışma.", "Sit beside me. Stay quiet for a while; I will examine your chakra. Do not try to explain."),
        ],
        task=("Karin'in yanında bir süre sessizce otur.", "Sit quietly beside Karin for a while."),
        done=[
            ("narrator", "Lambanın fitili çıtırdıyor. Ellerin dizlerinde. Karin gözlerini açana kadar bekliyorsun.", "The lamp wick crackles. Your hands rest on your knees. You wait until Karin opens her eyes."),
            ("rec_karin", "Öfke var. Keder de. Nedenini bildiğimi sanma; sadece oradalar.", "There is anger. Grief, too. Do not think I know why; they are simply there."),
        ],
        ask=[
            ("rec_karin", "Bu kadar öfkeyle kararlarına ne kadar güveniyorsun?", "With that much anger, how much do you trust your decisions?"),
        ],
        right=[
            ("\"Her kararımı berrak veremem. Bunu fark edersen söylemeni isterim.\"", "\"I cannot make every decision clearly. If you notice it, I want you to tell me.\""),
            ("\"İçimdeki öfkeyi inkâr etmeyeceğim. Onu yönetebildiğimden her zaman emin değilim.\"", "\"I will not deny the anger inside me. I am not always sure I can control it.\""),
        ],
        wrong=(
            "\"Öfkemi çoktan geride bıraktım. Artık bütün kararlarım yalnız hesap işi.\"",
            "\"I left my anger behind long ago. Every decision I make now is purely calculated.\"",
        ),
        yes=[
            ("rec_karin", "Tamam. Katılırım. Bir şey söylersem de beni duymazlıktan gelme.", "All right. I will join. When I speak up, do not pretend you cannot hear me."),
            ("whisper", 'Çakrandan her şeyi gördü. Ben de görüyorum. İçin simsiyah, baba.', "She saw everything in your chakra. So do I. You're black inside, Dad."),
        ],
        no=[
            ("rec_karin", "Az önce hissettiğim şeyi yok saymamı istiyorsun. Daha ilk konuşmada.", "You want me to ignore what I just sensed. In our very first conversation."),
            ("narrator", "Karin lambayı alıp sığınaktan çıkıyor. Oturduğun yer karanlıkta kalıyor.", "Karin takes the lamp and leaves the shelter. Your seat falls into darkness."),
        ],
    ),
    "jugo": dict(
        start=[
            ("narrator", "Orman içindeki açıklıkta ağaç kabukları parçalanmış. Jugo, devrilmiş bir gövdenin yanında nefesini düzeltmeye çalışıyor.", "Bark lies torn in the forest clearing. Jugo tries to steady his breathing beside a fallen trunk."),
        ],
        meet=[
            ("rec_jugo", "Yaklaşma. Henüz geçmedi.", "Do not come closer. It has not passed yet."),
            ("you", "Beş köye karşı bir teşkilat kuruyorum. Seninle konuşmak istiyorum.", "I am forming an organisation against the five villages. I want to speak with you."),
            ("narrator", "Jugo'nun eli gövdeye kapanıyor. Söyleyeceği kelime nefesinde takılıyor.", "Jugo's hand closes on the trunk. The word he tries to say catches in his breath."),
            ("rec_jugo", "Geliyor... Sakin kal. Benimle dövüş; canım yarıya düşünce dur. Kendini öfkeme kaptırma.", "It is coming... Stay calm. Fight me; stop when my strength falls to half. Do not let my rage take you too."),
        ],
        task=("Sakin kalarak Jugo'ya dayan; canını yarıya indirince dur.", "Stay calm and withstand Jugo; stop when he reaches half health."),
        done=[
            ("narrator", "Ellerini indiriyorsun. Jugo'nun nefesi yavaşlıyor. Açıklıkta yeniden yaprakları duyuyorsun.", "You lower your hands. Jugo's breathing slows. You can hear the leaves in the clearing again."),
            ("rec_jugo", "Durabildin.", "You could stop."),
        ],
        ask=[
            ("rec_jugo", "İçimdeki şey geri geldiğinde benden ne isteyeceksin?", "When the thing inside me returns, what will you ask of me?"),
        ],
        right=[
            ("\"Önce geri çekilmeni. Ben de öfkemi taşıyorum; her geldiğinde ona yol vermek zorunda değiliz.\"", "\"To withdraw first. I carry anger too; we do not have to give way every time it comes.\""),
            ("\"Kontrolü kaybetmeden haber vermeni. Sana durabileceğin bir yer ayırırız.\"", "\"To warn me before you lose control. We will make sure you have somewhere to stop.\""),
        ],
        wrong=(
            "\"Onu düşmanın karşısında serbest bırakmanı. Öfkeni savaşta kullanırsan sonunda onunla barışırsın.\"",
            "\"To release it against the enemy. If you use your rage in war, you will eventually make peace with it.\"",
        ),
        yes=[
            ("rec_jugo", "Benden durmamı da isteyeceksen... Gelebilirim.", "If you will ask me to stop, too... I can come."),
            ("whisper", "Birini daha yalnız bırakmadın, öyle mi? Beni bıraktın ama. Beni bıraktın!", "You didn't leave someone else alone, is that it? But you left me. You left me!"),
            ("whisper", 'Öfkesini zincirleyebiliyor. Sen zincirlemedin. Hepsi senin yüzünden oldu. Hepsi.', "He can chain his rage. You didn't. All of it happened because of you. All of it."),
        ],
        no=[
            ("rec_jugo", "Ben onu susturmaya çalışıyorum. Sen daha yüksek sesle duymak istiyorsun.", "I am trying to quiet it. You want to hear it louder."),
            ("narrator", "Jugo ağaçların arasına çekiliyor. Peşinden gitmiyorsun.", "Jugo withdraws between the trees. You do not follow."),
        ],
    ),
}
