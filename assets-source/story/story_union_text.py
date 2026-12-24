"""The words of the White Road (story_union.py). Drafted by Codex (gpt-6.1-sol) on 25 Nov 2026, then edited by hand.
"whisper" lines are shown as Akari; "npc" is the task's speaker."""

TASKS = {
    "leaf_orphans": dict(
        npc=("leaf_jonin", "Nao Fujita"),
        title=("Boş Sandalyeler", "Empty Chairs"),
        start=[
            ("narrator", "Yaprak'ta ekmek kuyruğu eski akademinin önüne kadar uzanıyor. Savaş yetimhanesi artık orada.", "In the Leaf, the bread queue reaches the old academy. It houses the war orphanage now."),
        ],
        meet=[
            ("narrator", "İçeride kaşık sesleri var. Nao, boş sandalyeleri duvarın dibine topluyor.", "Spoons clink inside. Nao stacks the empty chairs against the wall."),
            ("npc", "İsimlerini sormuyoruz gelenlerin. Önce önlerine bir tabak koyuyoruz.", "We don't ask new arrivals their names. We put a plate in front of them first."),
            ("whisper", "Onlara ekmek getir, baba. Annemi senin yüzünden kaybettim. Bunu da doyurabilir misin?", "Bring them bread, Dad. I lost Mother because of you. Can you feed that away too?"),
            ("npc", "Fırın yetişemiyor. Yetimhane için 16 ekmek getirir misin?", "The bakery can't keep up. Will you bring 16 loaves for the orphanage?"),
        ],
        task=("Savaş yetimhanesine 16 ekmek getir.", "Bring 16 loaves of bread to the war orphanage."),
        done=[
            ("narrator", "Nao ekmekleri sayıyor. Sonuncusunu bölmeden önce bir an duruyor.", "Nao counts the loaves. Before dividing the last one, she pauses."),
            ("npc", "Kapıda Kum'dan gelen aileler de var. Tenceremiz aynı, listelerimiz ayrı.", "Families from the Sand are at the door too. We share a pot, but keep separate lists."),
        ],
        ask=[
            ("npc", "Önce buradaki kayıtlı çocukları mı doyuralım, gelenlerle birlikte mi dağıtalım?", "Should we feed the children registered here first, or share with the new arrivals?"),
        ],
        options=[
            dict(
                tr='"Önce kayıtlı çocukların payını ayır."',
                en='"Set aside the registered children\'s portions first."',
                trust={"leaf": 20, "sand": -5},
                after=[
                    ("npc", "Payları ayırırım. Kapıdakilere de bugün neden beklediklerini ben söylerim.", "I'll set them aside. I'll tell those at the door why they must wait today."),
                ],
            ),
            dict(
                tr='"Köy sorma. Her tabağa aynı payı koy."',
                en='"Don\'t ask their village. Give every plate an equal share."',
                trust={"leaf": 10, "sand": 15},
                after=[
                    ("narrator", "Nao ikinci listeyi ilkinin altına koyuyor. Ekmek bıçağını yeniden eline alıyor.", "Nao places the second list beneath the first and picks up the bread knife again."),
                ],
            ),
        ],
    ),
    "leaf_registry": dict(
        npc=("leaf_chunin", "Mika Arai"),
        title=("Bir İsim Daha", "One More Name"),
        start=[
            ("narrator", "Kayıp defterine bakan bir anne, Yaprak kayıt evinin önünde bekliyor. Kızıl Ova'ya giden yolu soruyor.", "A mother studying the missing register waits outside the Leaf records office. She asks the way to the Red Plain."),
        ],
        meet=[
            ("narrator", "Mika defteri kapatmıyor. Parmağı aynı satırda duruyor.", "Mika leaves the register open, her finger resting on the same line."),
            ("npc", "Oğlumun adı burada yok. Mezar listesinin son sayfaları köye hiç gelmemiş.", "My son's name isn't here. The last pages of the burial list never reached the village."),
            ("npc", "Yaşıyor diye konuşanlardan da öldü diye konuşanlardan da yoruldum.", "I'm tired of people telling me he's alive. Tired of people telling me he's dead too."),
            ("npc", "Beni Kızıl Ova'daki toplu mezara götür. Adına kendim bakacağım.", "Take me to the mass grave on the Red Plain. I'll look for his name myself."),
        ],
        task=("Mika'ya Kızıl Ova'daki toplu mezara kadar eşlik et.", "Escort Mika to the mass grave on the Red Plain."),
        done=[
            ("narrator", "Mika oğlunun adını buluyor. Parmağını harflerin üzerinde tutuyor. Rüzgâr sayfayı çeviremiyor.", "Mika finds her son's name. She holds her finger over the letters. The wind cannot turn the page."),
            ("npc", "Yanındaki Sisli asker de onun yaşındaymış. Ailesine haber verilmemiş.", "The Mist soldier listed beside him was his age. His family hasn't been told."),
            ("whisper", "Benim adımı hangi taşta arayacaksın, baba? Beni bekletirken bir rütbenin peşindeydin.", "Which stone will you search for my name on, Dad? You were chasing a rank while I waited."),
        ],
        ask=[
            ("npc", "Kayıt evine dönünce önce Yaprak'ın listesini mi tamamlayalım, bütün isimleri mi gönderelim?", "When we return, should we finish the Leaf list first, or send every name to its village?"),
        ],
        options=[
            dict(
                tr='"Önce Yaprak\'ta bekleyen ailelere haber verelim."',
                en='"Let\'s notify the waiting families in the Leaf first."',
                trust={"leaf": 20, "mist": -5},
                after=[
                    ("npc", "Bugün birkaç kapı daha çalınacak. Bunu artık ertelemeyeceğim.", "More doors will be knocked on today. I won't put it off again."),
                ],
            ),
            dict(
                tr='"Bütün isimleri gönderelim. Orada da bekleyenler var."',
                en='"Send every name. Families are waiting there too."',
                trust={"leaf": 10, "mist": 15},
                after=[
                    ("npc", "Oğlumun satırının bir kopyasını alacağım. Defterin geri kalanı burada kalmasın.", "I'll take a copy of my son's entry. The rest of the register shouldn't stay here."),
                ],
            ),
        ],
    ),
    "leaf_mines": dict(
        npc=("leaf_jonin", "Ren Ishida"),
        title=("Basılmayan Toprak", "Untrodden Ground"),
        start=[
            ("narrator", "Yaprak sınırındaki eski mayın tarlasından metal sesleri geliyor. Ren, yolcuları başka yola çeviriyor.", "Metal clangs in the old minefield on the Leaf border. Ren turns travellers onto another road."),
        ],
        meet=[
            ("narrator", "Uyarı levhası yüzüstü devrilmiş. Ren onu kaldırırken toprağa basacağı yeri kontrol ediyor.", "The warning sign lies face down. Ren checks his footing before lifting it."),
            ("npc", "Dört haydut mayınların parçalarını söküyor. Satılacak metal arıyorlar.", "Four bandits are stripping parts from the mines. They're looking for metal to sell."),
            ("npc", "Bizim işaretlerimizi de söktüler. Burayı yeniden güvenli sanacaklar.", "They pulled out our markers too. People will think this ground is safe again."),
            ("npc", "Sınırdaki mayın tarlasını yağmalayan dört haydudu durdur.", "Stop the four bandits looting the border minefield."),
        ],
        task=("Mayın tarlasını yağmalayan 4 haydudu yen.", "Defeat the 4 bandits looting the minefield."),
        done=[
            ("narrator", "Metal sesleri kesiliyor. Ren, ele geçirilen sınır krokisini dizinin üstünde açıyor.", "The clanging stops. Ren unfolds the recovered border sketch across his knee."),
            ("npc", "Mayınlar sınırın Taş tarafına da uzanıyor. Bu kroki karakollarımızı da gösteriyor.", "The mines extend onto the Stone side. This sketch also marks our outposts."),
            ("whisper", 'Toprağı temizliyorsun. Benim üstüme hiç kimse toprak bile atmadı, baba.', "You're clearing the ground. No one ever even threw earth over me, Dad."),
        ],
        ask=[
            ("npc", "Krokiyi Taş'a olduğu gibi mi gönderelim, yalnız tehlikeli alanı mı bildirelim?", "Should we send the complete sketch to the Stone, or report only the dangerous ground?"),
        ],
        options=[
            dict(
                tr='"Karakolları çıkar. Mayınların yerini bildir."',
                en='"Remove the outposts. Send the mine locations."',
                trust={"leaf": 20, "stone": -5},
                after=[
                    ("npc", "Uyarıyı yollarım. Tam krokiyi neden sakladığımızı da soracaklar.", "I'll send the warning. They'll ask why we kept the complete sketch."),
                ],
            ),
            dict(
                tr='"Tam krokiyi gönder. Onlar da aynı toprakta yürüyor."',
                en='"Send the complete sketch. They walk the same ground."',
                trust={"leaf": 10, "stone": 15},
                after=[
                    ("npc", "Karakollarımızı görecekler. İlk ortak devriyenin yolu da belli olacak.", "They'll see our outposts. It will also give us a route for the first joint patrol."),
                ],
            ),
        ],
    ),
    "sand_well": dict(
        npc=("sand_chunin", "Sena Mori"),
        title=("Kuyunun Başında", "At the Well"),
        start=[
            ("narrator", "Kum'un eski kuyusunda makara dönmüyor. Onarım ekibi, nöbet tutacak birini bekliyor.", "The pulley at the Sand's old well has stopped turning. The repair crew waits for someone to stand watch."),
        ],
        meet=[
            ("narrator", "Kovalar kuru taşlara sürtünüyor. Kuyruğun sonunda Taş işareti taşıyan iki su kabı var.", "Buckets scrape against dry stone. Two water jars bearing the Stone emblem stand at the end of the queue."),
            ("npc", "Ustalar aşağı inecek. Yukarıda su sırası yüzünden kavga çıkmasını istemiyorum.", "The workers need to go down. I don't want a fight over water up here."),
            ("whisper", "Başkalarının dönmesini bekleyebiliyormuşsun. Bana üç gün demiştin, baba. Dördüncü günü rütbene verdin.", "So you can wait for others to return. You promised me three days, Dad. You gave the fourth to your rank."),
            ("npc", "Kuyuyu onarırken burada kal. Ekip çıkana kadar nöbet tut.", "Stay here while we repair the well. Stand watch until the crew comes back up."),
        ],
        task=("Kuyu onarılırken başında bekle ve nöbet tut.", "Wait and stand watch while the well is repaired."),
        done=[
            ("narrator", "Makara bir kez takılıyor. Sonra ilk dolu kova yukarı çıkıyor.", "The pulley catches once. Then the first full bucket comes up."),
            ("npc", "Taş su istiyor. Kum'un depoları da boş. Vereceğimiz cevap geceki görüşmeye gidecek.", "The Stone needs water. The Sand's reserves are empty too. Our answer will reach tonight's talks."),
        ],
        ask=[
            ("npc", "Suyu Taş ile paylaşalım mı, bu kuyuyu Kum'a mı bırakalım?", "Should we share the water with the Stone, or keep this well for the Sand?"),
        ],
        options=[
            dict(
                tr='"Kum\'un ihtiyacını ayır, kalanı Taş ile paylaş."',
                en='"Set aside the Sand\'s needs and share the rest with the Stone."',
                trust={"sand": 10, "stone": 20},
                after=[
                    ("npc", "Taş'ın kaplarını da dolduracağız. Payın sürmesi için gece yazılı bir anlaşma gerekecek.", "We'll fill the Stone jars too. Keeping that share will require a written agreement tonight."),
                ],
            ),
            dict(
                tr='"Bu kuyu Kum\'a kalsın."',
                en='"Keep this well for the Sand."',
                trust={"sand": 20, "stone": -10},
                after=[
                    ("npc", "Taş'ın kapları boş dönecek. Geceki masada ilk bunu soracaklar.", "The Stone jars will return empty. That will be their first question at tonight's table."),
                ],
            ),
        ],
    ),
    "sand_workshop": dict(
        npc=("sand_jonin", "Jun Kase"),
        title=("Ustanın Tezgâhı", "The Master's Bench"),
        start=[
            ("narrator", "Yuzuki'nin tanıdığı kukla ustası, Kum'daki yanmış atölyesini yeniden açmaya çalışıyor. Kapıda Jun bekliyor.", "A puppet maker Yuzuki knows is trying to reopen his burned workshop in the Sand. Jun waits at the door."),
        ],
        meet=[
            ("narrator", "Tezgâhın bir ayağı eksik. Usta, kömürleşmiş bir çekmeceyi sessizce temizliyor.", "The bench is missing a leg. The master quietly cleans a charred drawer."),
            ("npc", "Yuzuki ondan öğrenmişti. İpi fazla gerince kuklanın elinin nasıl kilitlendiğini hâlâ anlatır.", "Yuzuki learned from him. She still talks about how pulling a cord too tight locks a puppet's hand."),
            ("npc", "Savaşta atölye yandı. Ustanın bildikleri kaldı, çalışacak yeri kalmadı.", "The workshop burned during the war. He still has his knowledge, but nowhere to work."),
            ("npc", "Yeniden kurabilmemiz için 16 ip ve 16 meşe tahtası getir.", "Bring 16 strings and 16 oak planks so we can rebuild."),
        ],
        task=("Atölyeye 16 ip ve 16 meşe tahtası getir.", "Bring 16 strings and 16 oak planks to the workshop."),
        done=[
            ("narrator", "Usta yeni tahtayı eski tezgâhın üstüne koyuyor. İlk kez çekmeceyi kapatıyor.", "The master lays a new plank across the old bench. For the first time, he closes the drawer."),
            ("npc", "Taş'tan da çıraklık isteyenler var. Buradaki ustalar savaşta kullandıkları düzenekleri göstermekten çekiniyor.", "Applicants from the Stone want apprenticeships too. Our craftsmen hesitate to reveal mechanisms they used in the war."),
            ("whisper", 'Kuklalar yine dans edecek. Ben bir daha dans edemeyeceğim. Senin yüzünden.', 'The puppets will dance again. I never will. Because of you.'),
        ],
        ask=[
            ("npc", "İlk çırakları yalnız Kum'dan mı alalım, Taş'a da yer açalım mı?", "Should the first apprentices come only from the Sand, or should we make room for the Stone too?"),
        ],
        options=[
            dict(
                tr='"İlk dönem Kum\'un çıraklarıyla başlasın."',
                en='"Begin the first term with apprentices from the Sand."',
                trust={"sand": 20, "stone": -5},
                after=[
                    ("npc", "Ustalar rahatlayacak. Taş'takilere beklemeleri gerektiğini yazacağım.", "The craftsmen will be relieved. I'll tell the Stone applicants they must wait."),
                ],
            ),
            dict(
                tr='"Taş\'tan da çırak al. Aynı tezgâhta öğrensinler."',
                en='"Take apprentices from the Stone too. Let them learn at the same bench."',
                trust={"sand": 10, "stone": 15},
                after=[
                    ("npc", "Usta ikinci bir tabure istedi. Sanırım cevabını vermişti zaten.", "The master asked for a second stool. I think he'd already made his decision."),
                ],
            ),
        ],
    ),
    "sand_caravan": dict(
        npc=("sand_genin", "Riku Hase"),
        title=("Dönmeyen Kervan", "The Missing Caravan"),
        start=[
            ("narrator", "Kum'un kervan avlusunda yük terazisi boş duruyor. Son kervandan yalnız bir araba dönmüş.", "The loading scales stand empty in the Sand caravan yard. Only one wagon returned from the last caravan."),
        ],
        meet=[
            ("narrator", "Riku kırılmış bir araba tekerini duvara yaslıyor. Eli hâlâ titriyor.", "Riku props a broken wagon wheel against the wall. His hand is still shaking."),
            ("npc", "Dört kişilerdi. Su arabasını bırakıp ilaç sandıklarını aldılar.", "There were four of them. They left the water wagon and took the medicine crates."),
            ("npc", "Yükün bir kısmı Bulut'a gidiyordu. Şimdi herkes kendi sandığını önce istiyor.", "Part of the cargo was bound for the Cloud. Now everyone wants their own crates back first."),
            ("npc", "Kervanı soyan dört haydudu yen. Yol yeniden açılsın.", "Defeat the four bandits who robbed the caravan. Open the road again."),
        ],
        task=("Kervanı soyan 4 haydudu yen.", "Defeat the 4 bandits who robbed the caravan."),
        done=[
            ("narrator", "Geri alınan sandıklar avluya diziliyor. Riku, Bulut mühürlü olanları ayırıyor.", "The recovered crates are lined up in the yard. Riku separates those bearing Cloud seals."),
            ("whisper", 'Kervan eve dönüyor. Ne güzel. Sen dönmemiştin, hatırladın mı? Dördüncü gün.', "The caravan is going home. How lovely. You didn't, remember? The fourth day."),
        ],
        ask=[
            ("npc", "Önce Kum'un eksilen stokunu mu tamamlayalım, Bulut'un yükünü hemen mi gönderelim?", "Should we replenish the Sand's stocks first, or send the Cloud's cargo immediately?"),
        ],
        options=[
            dict(
                tr='"Önce Kum\'un stokunu tamamla."',
                en='"Replenish the Sand\'s stocks first."',
                trust={"sand": 20, "cloud": -5},
                after=[
                    ("npc", "Bulut'un teslimatı gecikecek. Mühürlü sandıkların burada beklediğini saklamam.", "The Cloud delivery will be delayed. I won't hide that their sealed crates are waiting here."),
                ],
            ),
            dict(
                tr='"Bulut\'un yükünü gönder. Verilen tarih geçmesin."',
                en='"Send the Cloud\'s cargo. Meet the promised date."',
                trust={"sand": 10, "cloud": 15},
                after=[
                    ("npc", "Bu kez nöbet çizelgesini de arabacıya vereceğim. Yolda yalnız kalmayacaklar.", "This time I'll give the driver the patrol schedule too. They won't be alone on the road."),
                ],
            ),
        ],
    ),
    "mist_prisoners": dict(
        npc=("mist_jonin", "Aya Mizuno"),
        title=("Açılmayan Kapı", "The Unopened Door"),
        start=[
            ("narrator", "Sis'in eski gözetim evinde hâlâ Bulut esirleri tutuluyor. Barış haberi kapıya kadar gelmiş.", "Cloud prisoners are still held in the Mist's old watch house. News of peace has reached the door."),
        ],
        meet=[
            ("narrator", "Aya bir tabureyi kapının önünden çekiyor. İçeride konuşmalar kesiliyor.", "Aya moves a stool away from the door. The conversations inside stop."),
            ("npc", "Savaş bitti. Dönüş emri gelmedi. İkisi arasındaki farkı her gün bana soruyorlar.", "The war ended. No release order came. Every day they ask me why those are different things."),
            ("whisper", "Sen de kapı açılınca her şey düzelecek diyorsun. Ben o kapıda öldüm, baba. Annem de senin yüzünden öldü.", "You think an open door will fix everything too. I died behind that door, Dad. Mother died because of you too."),
            ("npc", "Bir süre burada kal. Bulut esirleriyle konuş; karar vermeden onları dinle.", "Stay here a while. Talk to the Cloud prisoners; hear them before deciding."),
        ],
        task=("Gözetim evinde bekle ve Bulut esirleriyle konuş.", "Wait at the watch house and talk to the Cloud prisoners."),
        done=[
            ("narrator", "Sorular bitiyor. İçeriden biri, dönüş yolunun hâlâ açık olup olmadığını soruyor.", "The questions run out. Someone inside asks whether the road home is still open."),
            ("npc", "Bulut'ta bizimkiler de var. Buradaki karar, oradaki takası etkileyecek.", "Our people are held in the Cloud too. This decision will affect the exchange there."),
        ],
        ask=[
            ("npc", "Bulut esirlerini şimdi salalım mı, karşılıklı takasa kadar tutalım mı?", "Should we release the Cloud prisoners now, or hold them until a mutual exchange?"),
        ],
        options=[
            dict(
                tr='"Şimdi sal. Dönüşlerini takas şartına bağlama."',
                en='"Release them now. Don\'t make their return conditional on an exchange."',
                trust={"mist": 10, "cloud": 20},
                after=[
                    ("npc", "Kapıyı açacağım. Bulut'a da bizimkilerin dönüşünü beklediğimizi yazacağım.", "I'll open the door. I'll tell the Cloud we're waiting for our people to return too."),
                ],
            ),
            dict(
                tr='"Karşılıklı takas kesinleşene kadar tut."',
                en='"Hold them until a mutual exchange is confirmed."',
                trust={"mist": 20, "cloud": -10},
                after=[
                    ("npc", "Takas talebini bugün gönderirim. Kapının kapalı kaldığı her günün hesabını soracaklar.", "I'll send the exchange request today. They'll demand an answer for every day this door stays shut."),
                ],
            ),
        ],
    ),
    "mist_amnesty": dict(
        npc=("mist_chunin", "Nami Suda"),
        title=("Gece Gelenler", "Those Who Come at Night"),
        start=[
            ("narrator", "Sis'te eski eğitim avlusunun kapısı yalnız gece açılıyor. Nami, af isteyen genç ninjaları orada topluyor.", "In the Mist, the old training yard opens only at night. Nami gathers young shinobi seeking amnesty there."),
        ],
        meet=[
            ("narrator", "Nami yerdeki eski köy armasını ters çeviriyor. Gelenler yüzlerini saklamıyor.", "Nami turns an old village crest face down on the ground. The arrivals do not hide their faces."),
            ("npc", "Savaşta suç işlediler. Emir aldıklarını söylüyorlar. Bazıları artık bunun yetmediğini biliyor.", "They committed crimes during the war. They say they followed orders. Some know that isn't enough anymore."),
            ("npc", "Gündüz gelirlerse aileler kapıda toplanacak. Hiç konuşamayacağız.", "If they come by day, families will gather at the gate. We won't get a word spoken."),
            ("npc", "Gece burada onlarla buluş. Af isterken neyi kabul ettiklerini duyalım.", "Meet them here at night. Let's hear what responsibility they accept when they ask for amnesty."),
        ],
        task=("Gece eski eğitim avlusunda af isteyen genç ninjalarla buluş.", "Meet the young shinobi seeking amnesty in the old training yard at night."),
        done=[
            ("narrator", "İfadeler masada duruyor. Kimse ilk imzayı atmak istemiyor.", "Their statements lie on the table. No one wants to sign first."),
            ("whisper", "Onlar en azından yaptıklarını söylüyor. Sen susuyorsun, baba. Senden nefret ediyorum.", "At least they say what they did. You stay silent, Dad. I hate you."),
        ],
        ask=[
            ("npc", "Af karşılığında onarım işi mi verelim, önce ortak bir mahkemeye mi gönderelim?", "Should amnesty require rebuilding work, or should they face a joint court first?"),
        ],
        options=[
            dict(
                tr='"Silah bıraksınlar, ifade versinler ve onarımda çalışsınlar."',
                en='"Require disarmament, testimony and rebuilding work."',
                trust={"mist": 20, "cloud": -5},
                after=[
                    ("npc", "Af koşullu olacak. İhlal edenin dosyası yeniden açılacak.", "The amnesty will be conditional. Any breach will reopen their case."),
                ],
            ),
            dict(
                tr='"Önce Sis ve Bulut\'un ortak mahkemesi dinlesin."',
                en='"Let a joint Mist and Cloud court hear them first."',
                trust={"mist": 10, "cloud": 15},
                after=[
                    ("npc", "Kendi köylerinin sözü son söz olmayacak. Bunu onlara şimdi anlatacağım.", "Their own village won't have the final word. I'll explain that to them now."),
                ],
            ),
        ],
    ),
    "mist_harbor": dict(
        npc=("mist_genin", "Toma Kishi"),
        title=("Liman Çanı", "The Harbour Bell"),
        start=[
            ("narrator", "Sis limanında çan durmadan çalıyor. Depoların arasındaki dar geçitten sıcak hava vuruyor.", "The bell rings without pause in the Mist harbour. Heat pours from the narrow passage between warehouses."),
        ],
        meet=[
            ("narrator", "Toma, kuru bir halatı alevlerin önünden çekiyor. Sesini duyurmak için iki kez sesleniyor.", "Toma pulls a dry rope away from the flames. He calls twice before he can be heard."),
            ("npc", "Yangını iskeleye varmadan tutmalıyız. Pompanın hortumu koptu.", "We must contain the fire before it reaches the pier. The pump hose has split."),
            ("npc", "Ekip depoda. Suyu elden ele taşıyoruz.", "The crew is in the warehouse. We're passing water hand to hand."),
            ("npc", "Liman yangını için 3 kova su getir. Şu geçide bırak.", "Bring 3 buckets of water for the harbour fire. Leave them by this passage."),
        ],
        task=("Liman yangınına 3 kova su getir.", "Bring 3 buckets of water to the harbour fire."),
        done=[
            ("narrator", "Çan susuyor. Islak tahtalardan yalnız damlama sesi geliyor.", "The bell falls silent. Only dripping water can be heard from the wet boards."),
            ("npc", "Yaprak'ın yardım iskelesi de yandı. Elimizdeki onarım ekibi bir yere yeter.", "The Leaf relief pier burned too. We have enough repair workers for one site."),
            ("whisper", 'Bu liman. Beni bu limandan geçirdiler. Ateşi söndürüyorsun; benim ağladığımı kimse duymadı.', 'This harbour. They brought me through this harbour. You put out the fire; no one heard me cry.'),
        ],
        ask=[
            ("npc", "Önce Sis'in balıkçı iskelesini mi açalım, yardım gemilerinin yanaştığı yeri mi?", "Should we reopen the Mist fishing pier first, or the berth for relief ships?"),
        ],
        options=[
            dict(
                tr='"Balıkçı iskelesi. Köyün yiyeceği oradan geliyor."',
                en='"The fishing pier. It feeds the village."',
                trust={"mist": 20, "leaf": -5},
                after=[
                    ("npc", "Yardım gemileri açıkta bekleyecek. Balıkçılar sabah çıkabilecek.", "The relief ships will wait offshore. The fishing boats can leave in the morning."),
                ],
            ),
            dict(
                tr='"Yardım iskelesi. Gemiler yükünü indirebilsin."',
                en='"The relief pier. Let the ships unload."',
                trust={"mist": 10, "leaf": 15},
                after=[
                    ("npc", "İlk yükü burada paylaşacağız. Balıkçılara da onarım sırasını ben açıklayacağım.", "We'll share the first shipment here. I'll explain the repair schedule to the fishermen."),
                ],
            ),
        ],
    ),
    "cloud_jinchuriki": dict(
        npc=("cloud_jonin", "Rei Takeda"),
        title=("Pazardaki Boşluk", "The Gap in the Market"),
        start=[
            ("narrator", "Bulut pazarında bir sıra tezgâh erkenden kapanmış. Killer B geldiğinde insanlar yolun iki yanına çekiliyor.", "A row of stalls has closed early in the Cloud market. People move to either side when Killer B arrives."),
        ],
        meet=[
            ("narrator", "Rei, devrilmiş bir meyve kasasını kaldırıyor. Killer B açık kalan tek tezgâhın önünde bekliyor.", "Rei lifts an overturned fruit crate. Killer B waits at the only stall still open."),
            ("npc", "Onu tanıyorlar. Yine de savaş bitince içindeki canavardan daha çok korkmaya başladılar.", "They know him. Yet since the war ended, they've grown more afraid of the beast inside him."),
            ("whisper", "Onun içindekinden korkuyorlar. Senin yaptıklarını bilmiyorlar, baba. Barışın ne rahat.", "They fear what's inside him. They don't know what you did, Dad. What a comfortable peace you have."),
            ("npc", "Pazarda bir süre Killer B'nin yanında dur. İnsanların yaklaşmasına fırsat ver.", "Stand beside Killer B in the market for a while. Give people a chance to approach."),
        ],
        task=("Bulut pazarında Killer B'nin yanında dur ve bekle.", "Stand beside Killer B in the Cloud market and wait."),
        done=[
            ("narrator", "Bir dükkânın kepengi yeniden kalkıyor. Aranızdaki boşluğa ilk müşteri giriyor.", "A shop raises its shutter again. The first customer steps into the space around you."),
            ("npc", "Taş, jinchūriki'ler için ortak gözetim istiyor. Buradaki insanlar da cevap bekliyor.", "The Stone wants shared oversight of jinchūriki. People here are waiting for an answer too."),
        ],
        ask=[
            ("npc", "Onu sıradan bir köylü olarak mı tanıyacağız, ortak güvence düzenini mi kabul edeceğiz?", "Will we recognise him as an ordinary citizen, or accept a shared safeguards system?"),
        ],
        options=[
            dict(
                tr='"Killer B bir köylü. Özel gözetim koymayacağız."',
                en='"Killer B is a citizen. We won\'t place him under special oversight."',
                trust={"cloud": 20, "stone": -5},
                after=[
                    ("npc", "Bu kararın arkasında pazarda da mecliste de durmamız gerekecek.", "We'll have to stand by that decision in the market and in the council."),
                ],
            ),
            dict(
                tr='"Zorunlu gözetim yerine, rızasıyla ortak güvenlik görüşmeleri yapalım."',
                en='"Hold joint safety consultations with his consent instead of compulsory oversight."',
                trust={"cloud": 10, "stone": 15},
                after=[
                    ("npc", "Katılmayı reddederse cezalandırılmayacak. Metne bunu da yazdıracağım.", "He won't be punished if he declines. I'll have that written into the agreement."),
                ],
            ),
        ],
    ),
    "cloud_exchange": dict(
        npc=("cloud_chunin", "Ena Shiba"),
        title=("Dönüş Yolu", "The Road Back"),
        start=[
            ("narrator", "Sis'teki esir kararının ardından Bulut'ta takas hazırlığı başladı. Ena, bir Sis esiri için refakatçi arıyor.", "Following the prisoner decision in the Mist, the Cloud has begun preparing an exchange. Ena needs an escort for a Mist prisoner."),
        ],
        meet=[
            ("narrator", "Esirin elinde küçük bir bohça var. Ena, köyün dışındaki teslim noktasına giden yolu haritada gösteriyor.", "The prisoner holds a small bundle. Ena marks the route to the handover point outside the village on a map."),
            ("npc", "Sis'te kapılar açılmış da olsa takas bekleniyor da olsa, bizim tarafta yol başlamalı.", "Whether the Mist has opened its doors or is waiting for an exchange, the journey must begin on our side."),
            ("npc", "Teslim noktasında kayıt tutulacak. Yolda onu geri isteyen devriyelere belgeyi göster.", "The handover will be recorded at the handover point. Show the document to any patrol that demands his return."),
            ("npc", "Bu Sis esirine teslim noktasına kadar eşlik et.", "Escort this Mist prisoner to the handover point."),
        ],
        task=("Sis esirini teslim noktasına götür.", "Escort the Mist prisoner to the handover point."),
        done=[
            ("narrator", "Teslim görevlisi teslim belgesini imzalıyor. Esir bohçasını hâlâ yere bırakmıyor.", "The handover official signs the handover document. The prisoner still does not put down his bundle."),
            ("npc", "Sis'teki karar kayda geçti. Şimdi teslimden sonraki adımı belirlemeliyiz.", "The Mist decision is on record. Now we must decide what happens after the handover."),
            ("whisper", 'Bir esiri evine götürüyorsun. Beni kimse eve götürmedi, baba. Sen bile.', "You're taking a prisoner home. No one took me home, Dad. Not even you."),
            ("whisper", 'Keşke sen götürseydin. ...Hayır. Bunu söylemedim.', "I wish it had been you. ...No. I didn't say that."),
        ],
        ask=[
            ("npc", "Dönüş iznini karşılıklılık şartına mı bağlayalım, bu esirin yolunu ayrı mı açalım?", "Should onward release require reciprocity, or should we let this prisoner return independently?"),
        ],
        options=[
            dict(
                tr='"Karşılıklı teslim doğrulanana kadar teslim noktasında kalsın."',
                en='"Keep him at the handover point until reciprocal handover is confirmed."',
                trust={"cloud": 20, "mist": -5},
                after=[
                    ("npc", "Sis esirleri saldıysa doğrulamayı hemen isteyeceğim. Salmadıysa takas tarihini.", "If the Mist released the prisoners, I'll request confirmation immediately. Otherwise, I'll request an exchange date."),
                ],
            ),
            dict(
                tr='"Kendi köyüne dönsün. Diğer esirler için görüşmeyi sürdürelim."',
                en='"Let him return home. Continue negotiations for the other prisoners."',
                trust={"cloud": 10, "mist": 15},
                after=[
                    ("narrator", "Ena yol belgesine ikinci mührü basıyor. Bohça sonunda yere iniyor.", "Ena stamps the travel document a second time. At last, the bundle is set down."),
                ],
            ),
        ],
    ),
    "cloud_tower": dict(
        npc=("cloud_genin", "Haru Date"),
        title=("Fırtına Kulesi", "The Storm Tower"),
        start=[
            ("narrator", "Bulut'un fırtına kulesi ilk gök gürültüsünde kapatılıyor. Haru, kopmuş iletkenleri topluyor.", "The Cloud storm tower closes at the first roll of thunder. Haru gathers the broken conductors."),
        ],
        meet=[
            ("narrator", "Merdivenler rüzgârda inliyor. Haru, kule kapısını omzuyla açık tutuyor.", "The stairs groan in the wind. Haru holds the tower door open with his shoulder."),
            ("npc", "Savaşta bakırı söküp silah yapmışlar. Şimdi her fırtınada nöbeti bırakıyoruz.", "They stripped the copper for weapons during the war. Now we abandon the post whenever a storm comes."),
            ("npc", "Kule çalışmadan vadideki konvoyları uyaramıyoruz.", "Without the tower, we can't warn convoys in the valley."),
            ("npc", "İletkenleri yenilemek için 16 bakır külçe getir.", "Bring 16 copper ingots to replace the conductors."),
        ],
        task=("Fırtına kulesine 16 bakır külçe getir.", "Bring 16 copper ingots to the storm tower."),
        done=[
            ("narrator", "Yeni iletken yerine oturuyor. Haru ilk hava raporunu açıyor.", "The new conductor settles into place. Haru opens the first weather report."),
            ("npc", "Kum'un kervanları bu uyarıları istiyor. Askerî işaret düzenimizi öğrenmelerinden çekinenler var.", "Sand caravans want these warnings. Some fear they'll learn our military signalling system."),
            ("whisper", 'Kule yine fırtınayı haber verecek. Keşke biri bana da haber verseydi. Kapıda bir casus var diye.', 'The tower will warn of storms again. I wish someone had warned me. That there was a spy at the gate.'),
        ],
        ask=[
            ("npc", "Kum'a yalnız hava raporu mu verelim, uyarı ağına doğrudan mı bağlayalım?", "Should we send the Sand weather reports only, or connect them directly to the warning network?"),
        ],
        options=[
            dict(
                tr='"Yalnız hava raporunu gönder. İşaret düzeni Bulut\'ta kalsın."',
                en='"Send weather reports only. Keep the signalling system within the Cloud."',
                trust={"cloud": 20, "sand": -5},
                after=[
                    ("npc", "Raporları ayrı yazacağız. Gecikmeyi azaltmak için her vardiyaya bir haberci koyarım.", "We'll prepare separate reports. I'll assign a messenger to each shift to reduce delays."),
                ],
            ),
            dict(
                tr='"Kum\'u uyarı ağına bağla."',
                en='"Connect the Sand to the warning network."',
                trust={"cloud": 10, "sand": 15},
                after=[
                    ("npc", "İlk ortak işaret fırtına uyarısı olacak. Umarım uzun süre öyle kalır.", "The first shared signal will be a storm warning. I hope it stays that way for a long time."),
                ],
            ),
        ],
    ),
    "stone_mine": dict(
        npc=("stone_jonin", "Iori Seki"),
        title=("Tavanın Ağırlığı", "The Weight Above"),
        start=[
            ("narrator", "Taş'ın maden ağzında vardiya çanı çalmıyor. Çöken geçidin önüne boş sedyeler dizilmiş.", "The shift bell is silent at the Stone mine entrance. Empty stretchers line the collapsed passage."),
        ],
        meet=[
            ("narrator", "Iori konuşmadan önce tavana bakıyor. İçeriden yavaş bir gıcırdama geliyor.", "Iori looks up before speaking. A slow creak comes from inside."),
            ("npc", "Herkes dışarıda. İçeri yeniden girmek için destekleri değiştirmeliyiz.", "Everyone is out. We need new supports before anyone goes back in."),
            ("whisper", "Şimdi tavanı tutacaksın. Bizim kapımızı tutacakken kalmadın, baba. Annem senin yüzünden öldü.", "Now you'll hold up a roof. You weren't there to hold our door, Dad. Mother died because of you."),
            ("npc", "Destek kirişleri için 32 meşe kütüğü getir.", "Bring 32 oak logs for support beams."),
        ],
        task=("Madenin destek kirişleri için 32 meşe kütüğü getir.", "Bring 32 oak logs for the mine's support beams."),
        done=[
            ("narrator", "Yeni kirişler yerleşiyor. Gıcırdama kesilince herkes bir süre dinliyor.", "The new beams are fitted. When the creaking stops, everyone listens for a while."),
            ("npc", "Yaprak, yeniden açılacak madene ortak denetçi göndermek istiyor.", "The Leaf wants to send joint inspectors when the mine reopens."),
        ],
        ask=[
            ("npc", "Denetim Taş'ta mı kalsın, Yaprak'ın denetçilerini de mi alalım?", "Should inspections remain in Stone hands, or should we admit Leaf inspectors too?"),
        ],
        options=[
            dict(
                tr='"Taş denetlesin. Sonuçları diğer köylere gönderin."',
                en='"Let the Stone inspect it. Send the findings to the other villages."',
                trust={"stone": 20, "leaf": -5},
                after=[
                    ("npc", "Raporların imzası bize ait olacak. Bir daha çökerse sorumluluk da.", "Our signatures will be on the reports. If it collapses again, the responsibility will be ours too."),
                ],
            ),
            dict(
                tr='"Ortak denetim olsun. Yaprak\'ın denetçilerini çağırın."',
                en='"Use joint inspections. Invite the Leaf inspectors."',
                trust={"stone": 10, "leaf": 15},
                after=[
                    ("npc", "İlk inceleme üretim başlamadan yapılacak. Acele ettiren olursa seni de çağırırım.", "The first inspection will happen before production resumes. If anyone rushes us, I'll call you too."),
                ],
            ),
        ],
    ),
    "stone_water": dict(
        npc=("stone_chunin", "Suzu Imai"),
        title=("Geceki Su Payı", "Tonight's Water Share"),
        start=[
            ("narrator", "Kum kuyusundaki karar Taş'a ulaştı. Su görüşmesi, gece eski sınır hanında yapılacak.", "The decision at the Sand well has reached the Stone. Water talks will take place tonight at the old border inn."),
        ],
        meet=[
            ("narrator", "Suzu masaya iki boş bardak koyuyor. Kum heyeti için ayrılan sandalye henüz boş.", "Suzu sets two empty glasses on the table. The chair reserved for the Sand delegation is still empty."),
            ("npc", "Kuyuda verdiğin cevabı biliyoruz. Bu gece ya paylaşımı yazıya geçireceğiz ya da kapıyı yeniden çalacağız.", "We know your answer at the well. Tonight we'll either put that sharing in writing or ask again."),
            ("npc", "Taş'ın verecek işi ve malı var. Suyun geleceği günü bilmemiz gerekiyor.", "The Stone can offer labour and goods. We need to know when the water will come."),
            ("npc", "Gece görüşmesine katıl. Kum ile su anlaşmasının şartlarını belirleyelim.", "Join the talks tonight. Help us settle the terms of a water agreement with the Sand."),
        ],
        task=("Gece sınır hanında Kum ile su anlaşmasını görüş.", "Negotiate a water agreement with the Sand at the border inn at night."),
        done=[
            ("narrator", "Kum heyeti geliyor. Kuyudaki karar okunuyor; ardından iki yeni taslak masaya bırakılıyor.", "The Sand delegation arrives. The well decision is read aloud; then two new drafts are placed on the table."),
            ("npc", "İkisi de Kum'un onayını gerektiriyor. Biri sabit pay, diğeri kuraklığa göre değişen satış.", "Both require the Sand's approval. One sets a fixed share; the other offers sales adjusted for drought."),
            ("whisper", 'Suyu paylaşıyorlar. Annem kanını paylaşmak zorunda kaldı. Senin bir çiziğin yüzünden.', 'They share water. Mother was made to share her blood. Because of your scratch.'),
        ],
        ask=[
            ("npc", "Taş için sabit bir pay mı isteyelim, Kum'un belirleyeceği fazlayı mı alalım?", "Should we seek a fixed share for the Stone, or purchase the surplus determined by the Sand?"),
        ],
        options=[
            dict(
                tr='"Bakım işini paylaşalım; karşılığında Taş\'ın payı sabit olsun."',
                en='"Share the maintenance work in return for a fixed Stone allocation."',
                trust={"stone": 20, "sand": -5},
                after=[
                    ("npc", "Kum'un kendi kullanabileceği su azalacak. Bakım yükünü gerçekten üstlenmemiz gerekecek.", "The Sand will have less water for itself. We'll have to carry our share of the maintenance."),
                ],
            ),
            dict(
                tr='"Kum önce ihtiyacını ayırsın. Taş kalan suyu satın alsın."',
                en='"Let the Sand meet its needs first. The Stone can purchase the remaining water."',
                trust={"stone": 10, "sand": 15},
                after=[
                    ("npc", "Miktar garanti değil. Taş'ta bunu açık söyleyeceğim; olmayan suyu vaat etmem.", "The quantity isn't guaranteed. I'll say that plainly in the Stone; I won't promise water we don't have."),
                ],
            ),
        ],
    ),
    "stone_successor": dict(
        npc=("stone_jonin", "Daigo Nishi"),
        title=("Boşalmayan Koltuk", "The Occupied Seat"),
        start=[
            ("narrator", "Taş meclisinin kapısında iki ayrı dilekçe dolaşıyor: Kurotsuchi ve Akatsuchi. Ōnoki hâlâ görevde.", "Two petitions circulate outside the Stone council chamber: Kurotsuchi and Akatsuchi. Ōnoki remains in office."),
        ],
        meet=[
            ("narrator", "Daigo iki dilekçeyi yan yana koyuyor. Koridordaki tartışma kapı kapanınca da duyuluyor.", "Daigo lays the petitions side by side. The argument in the corridor carries through the closed door."),
            ("npc", "Biri Kurotsuchi'nin değişim getireceğini söylüyor. Diğeri Akatsuchi'nin köyü bir arada tutacağını.", "One side says Kurotsuchi will bring change. The other says Akatsuchi will hold the village together."),
            ("npc", "Ōnoki'nin yerine bugün kimse geçmiyor. Ama yarının kavgası bugünkü işleri durdurdu.", "No one is replacing Ōnoki today. But tomorrow's succession has brought today's work to a halt."),
            ("npc", "Burada kal. İki tarafı da dinle; birbirlerinin sözünü kesmeden konuşsunlar.", "Stay here. Hear both sides; let them speak without interrupting each other."),
        ],
        task=("Taş meclisinde bekle ve iki halef adayının destekçilerini dinle.", "Wait at the Stone council and hear both succession factions."),
        done=[
            ("narrator", "Son dilekçe de okunuyor. Koridor sonunda sessiz.", "The final petition is read. At last, the corridor is quiet."),
            ("whisper", 'Bir koltuk için kavga ediyorlar. Sen de bir rütbe için bizi bırakmıştın. Tanıdık geldi mi?', "They're fighting over a seat. You left us for a rank too. Does it sound familiar?"),
        ],
        ask=[
            ("npc", "Birliğe hangi geçiş planını önerelim: Kurotsuchi'nin reformlarını mı, Akatsuchi'nin sürekliliğini mi?", "Which transition plan should we propose to the union: Kurotsuchi's reforms or Akatsuchi's continuity?"),
        ],
        options=[
            dict(
                tr='"Kurotsuchi\'nin reform planı görüşülsün; son karar Taş\'ın olsun."',
                en='"Consider Kurotsuchi\'s reform plan; leave the final decision to the Stone."',
                trust={"stone": 15, "leaf": 10, "cloud": -5},
                after=[
                    ("npc", "Bu bir atama değil. Planı Ōnoki'ye sunacağım; haleflik kararını köy verecek.", "This isn't an appointment. I'll present the plan to Ōnoki; the village will decide the succession."),
                ],
            ),
            dict(
                tr='"Akatsuchi\'nin geçiş planı görüşülsün; son karar Taş\'ın olsun."',
                en='"Consider Akatsuchi\'s transition plan; leave the final decision to the Stone."',
                trust={"stone": 15, "cloud": 10, "leaf": -5},
                after=[
                    ("npc", "Görevler aksamadan geçiş istiyorsun. Bunu da Ōnoki'ye sunacağım; bugün koltuğu boşaltmıyoruz.", "You want a transition without disrupting duties. I'll present that to Ōnoki too; we aren't vacating his seat today."),
                ],
            ),
        ],
    ),
}

CARDS = {
    "border": dict(
        title=("Kapılardan Geçmek", "Through the Gates"),
        lines=[
            ("narrator", "İlk taslak masada. Yaprak geçişlerin açılmasını, Taş sınır kayıtlarının sürmesini istiyor.", "The first draft lies on the table. The Leaf wants open passage; the Stone wants border records maintained."),
            ("you", "Bir köy olacaksak, kapıda birbirimize ne soracağız?", "If we're to become one village, what will we ask each other at the gates?"),
        ],
        options=[
            dict(tr='"İç sınır kontrollerini kaldıralım."', en='"Remove internal border checks."', trust={"leaf": 15, "stone": -5}),
            dict(tr='"Geçiş serbest olsun; ortak kapılarda kayıt tutulsun."', en='"Allow free passage; keep records at shared gates."', trust={"stone": 15, "leaf": -5}),
        ],
    ),
    "orphans": dict(
        title=("Hangi Köyün Çocuğu?", "Whose Village?"),
        lines=[
            ("narrator", "Yetimhaneler birleşecek. Kum aile bağlarının korunmasını, Yaprak ortak yerleştirme listesini savunuyor.", "The orphanages will merge. The Sand favours preserving family ties; the Leaf proposes a shared placement register."),
            ("whisper", "Herkese ev bulacaksın demek. Bizim evimizi sen boş bıraktın, baba. Senden nefret ediyorum.", "So you'll find everyone a home. You left ours empty, Dad. I hate you."),
        ],
        options=[
            dict(tr='"Önce kendi köylerindeki akrabaları aransın."', en='"Look for relatives in their home villages first."', trust={"sand": 15, "leaf": -5}),
            dict(tr='"Köy ayrımı olmadan ortak yerleştirme listesi açılsın."', en='"Create a shared placement register across all villages."', trust={"leaf": 15, "sand": -5}),
        ],
    ),
    "hospital": dict(
        title=("İlk Yatak", "The First Bed"),
        lines=[
            ("narrator", "Tsunade ve Sakura'nın ortak hastane planı hazır. Yaprak mevcut hastanesini, Sis limanını öneriyor.", "Tsunade and Sakura's joint hospital plan is ready. The Leaf offers its existing hospital; the Mist proposes its harbour."),
            ("narrator", "İlk hastanenin yeri, hangi hastanın daha kısa yol gideceğini belirleyecek.", "The first hospital's location will decide which patients have a shorter journey."),
        ],
        options=[
            dict(tr='"Yaprak hastanesini genişletelim."', en='"Expand the Leaf hospital."', trust={"leaf": 15, "mist": -5}),
            dict(tr='"İlk ortak hastaneyi Sis limanında kuralım."', en='"Build the first joint hospital at the Mist harbour."', trust={"mist": 15, "leaf": -5}),
        ],
    ),
    "prisoners": dict(
        title=("Son Esir Listesi", "The Last Prisoner List"),
        lines=[
            ("narrator", "Sis ve Bulut görevlerinde verilen kararlar dosyada duruyor. Şimdi kalan bütün esirler için kural gerekiyor.", "The decisions made in the Mist and Cloud are on file. A rule is now needed for every remaining prisoner."),
            ("narrator", "Bulut dönüşleri hızlandırmak, Sis her ismi karşılıklı doğrulamak istiyor.", "The Cloud wants faster returns; the Mist wants every name verified by both sides."),
        ],
        options=[
            dict(tr='"Savaş esirleri bekletilmeden salınsın; teslim kayıtları sonra tamamlansın."', en='"Release prisoners of war promptly; complete handover records afterward."', trust={"cloud": 15, "mist": -5}),
            dict(tr='"İsimler doğrulansın; dönüşler karşılıklı ve aynı gün yapılsın."', en='"Verify the names and arrange reciprocal returns on the same day."', trust={"mist": 15, "cloud": -5}),
        ],
    ),
    "bijuu": dict(
        title=("Taşınan Korku", "The Fear They Carry"),
        lines=[
            ("narrator", "Bulut, jinchūriki'lere özel kısıtlama konmasını reddediyor. Taş, kuyruklu canavar gücü için ortak denetim istiyor.", "The Cloud rejects special restrictions on jinchūriki. The Stone seeks shared oversight of tailed-beast power."),
            ("you", "İnsanların haklarını ve bu gücün kullanımını aynı metinde belirlemeliyiz.", "We must define people's rights and the use of this power in the same charter."),
        ],
        options=[
            dict(tr='"Jinchūriki\'lere özel kurul kurulmasın; ortak yasalar herkese uygulansın."', en='"Create no special jinchūriki board; apply common law to everyone."', trust={"cloud": 15, "stone": -5}),
            dict(tr='"Hakları korunsun; görevde güç kullanımı ortak kurula bildirilsin."', en='"Protect their rights; require reports to a joint board on mission use of their power."', trust={"stone": 15, "cloud": -5}),
        ],
    ),
    "trade": dict(
        title=("İlk Ortak Yol", "The First Shared Route"),
        lines=[
            ("narrator", "Kum kara kervanlarının, Sis deniz taşımacılığının önce onarılmasını istiyor. İlk yılın bütçesi ikisine birden yetmiyor.", "The Sand wants caravan routes repaired first; the Mist favours sea freight. The first year's budget cannot fund both."),
        ],
        options=[
            dict(tr='"Önce Kum\'dan geçen kara yolunu onaralım."', en='"Repair the land route through the Sand first."', trust={"sand": 15, "mist": -5}),
            dict(tr='"Önce Sis limanlarını ortak ticarete açalım."', en='"Open the Mist harbours to shared trade first."', trust={"mist": 15, "sand": -5}),
        ],
    ),
    "army": dict(
        title=("Emri Kim Verecek?", "Who Gives the Order?"),
        lines=[
            ("narrator", "Bulut tek komuta istiyor. Taş, birliklerin bir süre yerel komutanlarla kalmasını savunuyor.", "The Cloud wants a single command. The Stone argues for keeping local commanders during the transition."),
            ("whisper", "Yine emirler, yine rütbeler. Beni bekletirken de bunları seçtin, baba. Barışın ne kadar sürecek?", "Orders and ranks again. You chose those while I waited too, Dad. How long will your peace last?"),
        ],
        options=[
            dict(tr='"Tek ordu, tek komuta; savaş kararı meclisten geçsin."', en='"One army, one command; war requires council approval."', trust={"cloud": 15, "stone": -5}),
            dict(tr='"Geçişte yerel birlikler kalsın; ortak savunmayı birlikte yönetsinler."', en='"Retain local units during the transition; coordinate common defence."', trust={"stone": 15, "cloud": -5}),
        ],
    ),
    "academy": dict(
        title=("Aynı Sınıf", "The Same Classroom"),
        lines=[
            ("narrator", "Yaprak tek merkez akademi öneriyor. Kum, öğrencilerin ailelerinden uzaklaşmadan ortak eğitim almasını istiyor.", "The Leaf proposes one central academy. The Sand wants a shared education that keeps students near their families."),
            ("narrator", "Eski ders kitaplarında öteki köylerin adı hâlâ düşman başlığında.", "The old textbooks still list the other villages under enemies."),
        ],
        options=[
            dict(tr='"Tek merkez akademi kuralım; öğrencileri birlikte yetiştirelim."', en='"Build one central academy and teach the students together."', trust={"leaf": 15, "sand": -5}),
            dict(tr='"Yerel okullar kalsın; müfredat ve öğretmenler ortak olsun."', en='"Keep local schools with a shared curriculum and teaching staff."', trust={"sand": 15, "leaf": -5}),
        ],
    ),
    "name": dict(
        title=("Birlik İçin Bir Ad", "A Name for the Union"),
        lines=[
            ("narrator", "Yeni köyün adının yazılacağı yer boş. Eski beş ad, belgenin altında yan yana duruyor.", "The space for the new village's name is empty. The five old names stand together beneath it."),
            ("whisper", "Adını değiştirince yaptıkların silinmedi, baba. Köylere de mi aynısını öğreteceksin?", "Changing your name didn't erase what you did, Dad. Will you teach the villages the same trick?"),
        ],
        options=[
            dict(tr="Beş Yol", en="Five Paths", name="Beş Yol", trust={"sand": 10, "stone": 10, "cloud": -5}),
            dict(tr="Yeni Şafak", en="New Dawn", name="Yeni Şafak", trust={"leaf": 10, "cloud": 10, "mist": -5}),
            dict(tr="Ortak Yuva", en="Shared Home", name="Ortak Yuva", trust={"mist": 10, "sand": 10, "stone": -5}),
        ],
    ),
    "capital": dict(
        title=("Merkezin Yeri", "The Seat of Government"),
        lines=[
            ("narrator", "Yaprak hazır binalarını sunuyor. Taş, Beş Yol Kavşağı'nda tarafsız bir merkez kurulmasını istiyor.", "The Leaf offers its existing buildings. The Stone proposes a neutral centre at the Crossroads of the Five Roads."),
            ("you", "Başkent olacak yer, öteki yerleşimlerin sahibi olmayacak.", "The capital will not own the other settlements."),
        ],
        options=[
            dict(tr='"İlk başkent Yaprak olsun; mevcut binaları kullanalım."', en='"Make the Leaf the first capital and use its existing buildings."', trust={"leaf": 15, "stone": -5}),
            dict(tr='"Beş Yol Kavşağı\'nda yeni bir merkez kuralım."', en='"Build a new centre at the Crossroads of the Five Roads."', trust={"stone": 15, "leaf": -5}),
        ],
    ),
    "banner": dict(
        title=("Aynı Direkte", "On the Same Pole"),
        lines=[
            ("narrator", "Sis, ortak sancakta beş eski işaretin kalmasını istiyor. Bulut, yeni köy için tek bir işaret öneriyor.", "The Mist wants all five old emblems on the shared banner. The Cloud proposes one emblem for the new village."),
            ("narrator", "Terzi bezi kesmeden bekliyor.", "The seamstress waits before cutting the cloth."),
        ],
        options=[
            dict(tr='"Beş eski işaret ortak sancakta yan yana dursun."', en='"Place all five old emblems side by side on the shared banner."', trust={"mist": 15, "cloud": -5}),
            dict(tr='"Yeni köyün tek bir ortak işareti olsun."', en='"Give the new village one shared emblem."', trust={"cloud": 15, "mist": -5}),
        ],
    ),
    "council": dict(
        title=("Beş Sandalye", "Five Seats"),
        lines=[
            ("narrator", "Mecliste beş Kage'nin birer oyu olacak. Kum olağan kararlarda çoğunluğu, Taş daha geniş uzlaşmayı savunuyor.", "The five Kage will each hold one council vote. The Sand favours a simple majority for ordinary decisions; the Stone seeks broader agreement."),
            ("you", "Birliğin Kage'si olsam da bu meclisi tek başıma geçersiz kılamayacağım.", "Even as the union's Kage, I won't be able to overrule this council alone."),
        ],
        options=[
            dict(tr='"Olağan kararlar üç oyla, savaş ve kurucu yasa değişiklikleri beş oyla geçsin."', en='"Require three votes for ordinary decisions and five for war or charter amendments."', trust={"sand": 15, "stone": -5}),
            dict(tr='"Olağan kararlar dört oyla, savaş ve kurucu yasa değişiklikleri beş oyla geçsin."', en='"Require four votes for ordinary decisions and five for war or charter amendments."', trust={"stone": 15, "sand": -5}),
        ],
    ),
}

SUMMIT = dict(
    begin=[
        ("narrator", "Beş Yol Kavşağı. Rüzgâr, masanın üstündeki beş belgenin köşelerini kaldırıyor. Uzakta yavaş bir ezgi duyuluyor.", "The Crossroads of the Five Roads. Wind lifts the corners of five documents on the table. A slow melody sounds in the distance."),
        ("narrator", "Tsunade, Gaara ve Mei yerlerini alıyor. Raikage ile Ōnoki karşılarına oturuyor. Masanın başındaki sandalye sana ayrılmış.", "Tsunade, Gaara and Mei take their places. The Raikage and Ōnoki sit opposite them. The seat at the head is reserved for you."),
        ("narrator", "Görev kayıtları ve on iki karar önlerinde duruyor. Kimse adını sormuyor. Yaptığın işi biliyorlar.", "The task records and twelve decisions lie before them. No one asks your name. They know your work."),
        ("you", "Bugün imzalarsak, yarın anlaşamadığımızda da aynı masaya döneceğiz.", "If we sign today, we'll return to this table when we disagree tomorrow."),
        ("whisper", "Üç gün demiştin, baba. Bir söz daha ver. Ben sana inanmıyorum. Senden nefret ediyorum.", "You said three days, Dad. Make another promise. I don't believe you. I hate you."),
        ("narrator", "Bir süre yalnız kâğıtların sesi var. Sonra vadinin girişindeki nöbetçi yere eğiliyor.", "For a while there is only the rustle of paper. Then the guard at the valley entrance ducks."),
    ],
    attack=[
        ("narrator", "İlk kunai masanın kenarına saplanıyor. Ezgi kesiliyor; sandalyeler taşta sürükleniyor.", "The first kunai strikes the table's edge. The melody stops; chairs scrape across stone."),
        ("narrator", "Beş köyün işaretlerini taşıyan maskeli sertlik yanlıları geçitlerden çıkıyor. Birleşmeyi durdurmak için kendi Kage'lerine de saldırıyorlar.", "Masked hardliners bearing the five villages' emblems emerge from the passes. To stop the union, they attack their own Kage as well."),
        ("you", "Geçitleri açık tutun! Yaralıları masanın arkasına alın!", "Keep the passes clear! Get the wounded behind the table!"),
    ],
    raijin=[
        ("narrator", "Bir saldırgan yanına sokulurken Raijin araya giriyor. Tek kelime etmeden seninle omuz omuza dövüşüyor.", "As an attacker closes on your flank, Raijin steps between you. Without a word, he fights shoulder to shoulder with you."),
        ("narrator", "Son saldırganın silahı yere düştüğünde Raijin geri çekiliyor. Gözünü bir an senden ayırmıyor; sonra vadinin dar yolunda kayboluyor.", "When the last attacker's weapon falls, Raijin steps back. His eyes stay on you for a moment; then he disappears down the narrow valley path."),
    ],
    end=[
        ("narrator", "Masa yeniden doğrultuluyor. Tsunade ilk belgeyi açıyor; Gaara kumla örtülen imza yerini temizliyor.", "The table is set upright again. Tsunade opens the first document; Gaara clears sand from the signature line."),
        ("narrator", "Mei, Raikage ve Ōnoki kararları son kez inceliyor. Beş Kage de kabul ediyor. Mühürler sırayla kâğıda basılıyor.", "Mei, the Raikage and Ōnoki review the decisions once more. All five Kage accept. Their seals press onto the paper in turn."),
        ("narrator", "Seçtiğin ad kurucu belgenin başına yazılıyor. Beş köy artık tek bir köy: Birlik.", "The name you chose is written at the head of the charter. The five villages are now one village: the union."),
        ("narrator", "Sen Birliğin Kage'si oluyorsun. Tsunade, Gaara, Mei, Raikage ve Ōnoki beş üyeli meclisi oluşturuyor.", "You become the union's Kage. Tsunade, Gaara, Mei, the Raikage and Ōnoki form its five-member council."),
        ("you", "İlk işimiz dönüş yollarını açmak. Sonra su, hastane ve bekleyen aileler.", "Our first task is opening the roads home. Then water, the hospital and the waiting families."),
        ("narrator", "Beş yerleşimin kapıları birbirine açılıyor. Nöbetçiler artık aynı kişileri müttefik sayıyor. Ezgi yeniden başlıyor; masada hâlâ yapılacak işler var.", "The five settlements open their gates to one another. Their guards now recognise the same allies. The melody resumes; work still waits on the table."),
    ],
    ending=[
        ("narrator", "Ekran kararıyor. Son nota yavaşça sönüyor.", "The screen fades to black. The last note slowly dies away."),
        ("narrator", "Beş yıllık savaşın boş bıraktığı evler bir günde dolmadı.", "Homes emptied by five years of war did not fill in a day."),
        ("narrator", "Birlik kaldı. Senin ne yaptığını hiç öğrenmediler.", "The union endured. They never learned what you had done."),
        ("narrator", "Sabah yine kapılar açılacak. Yine karar vermen gerekecek.", "The doors will open again in the morning. You will have to decide again."),
        ("whisper", "Sana Kage desinler. Annem senin yüzünden öldü. Senden hâlâ nefret ediyorum, baba.", "Let them call you Kage. Mother died because of you. I still hate you, Dad."),
        ("whisper", "...Ama annem bu kapıların açıldığını görmek isterdi. Bunu ona ben söyleyeceğim. Sen değil.", "...But Mother would have wanted to see these gates open. I'll be the one to tell her. Not you."),
        ("narrator", "Hikaye bitti.", "The story is over."),
    ],
)
