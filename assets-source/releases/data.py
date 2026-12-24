"""The eight blended natures: one table for the Java enum, the lang files and the icons.
kekkei: (id, English, Turkish, natures); jutsu: (id, English, Turkish, English text, Turkish text, chakra, ninjutsu points, JP)."""
R = [
 ("yoton", "Yoton (Lava Release)", "Yoton (Lav Stili)", ["FIRE", "EARTH"], "Lava Release", "Lav Stili", [
  ("melting_apparition", "Melting Apparition", "Eriten Hayalet", "Spits a falling fan of molten lava; it burns whoever it hits and leaves burning pools that slow and scorch.", "Ağzından yelpaze gibi lav püskürtür; değdiğini yakar, yerde yavaşlatan ve yakan lav birikintileri bırakır.", 180, 50, 50),
  ("quicklime", "Quicklime Congealing", "Sönmemiş Kireç", "A stream of quicklime sets around whoever it hits and holds them in place for six seconds.", "Kireç akıntısı değdiği kişinin üstünde katılaşır ve onu altı saniye yerine çakar.", 320, 200, 150),
  ("scorching_rocks", "Scorching Stream Rock", "Kavurucu Kayalar", "A volley of ten molten boulders that burst where they land.", "Düştüğü yerde patlayan on erimiş kayayı art arda fırlatır.", 700, 450, 400),
  ("rasenshuriken", "Lava Rasenshuriken", "Lav Rasenshuriken", "A spinning shuriken of wind and lava that cuts through everyone in its way and ends in a huge eruption.", "Yolundaki herkesi biçen, sonunda dev bir patlamayla etrafı lava boğan dönen shuriken.", 2600, 900, 900)]),
 ("futton", "Futton (Boil Release)", "Futton (Kaynama Stili)", ["FIRE", "WATER"], "Boil Release", "Kaynama Stili", [
  ("corrosive_mist", "Skilled Mist", "Aşındıran Sis", "A cloud of acid mist ahead of you: it eats armour, blinds, slows and burns for nine seconds.", "Önüne asit sisi yayar; dokuz saniye boyunca zırhı eritir, kör eder, yavaşlatır ve can yakar.", 260, 100, 75),
  ("steam_armor", "Steam Armour", "Buhar Zırhı", "For 30 seconds steam drives your body: speed, strength and a high jump; whoever comes close or strikes you is scalded.", "30 saniye boyunca buhar bedenini güçlendirir: hız, güç, yüksek zıplama; yanına gelen ya da sana vuran haşlanır.", 600, 350, 300),
  ("geysers", "Boiling Geysers", "Kaynar Gayzerler", "The ground boils and geysers burst out under every enemy around the spot you look at.", "Baktığın yerin çevresindeki her düşmanın altından kaynar su fışkırır ve onu havaya fırlatır.", 1100, 700, 650)]),
 ("ranton", "Ranton (Storm Release)", "Ranton (Fırtına Stili)", ["WATER", "LIGHTNING"], "Storm Release", "Fırtına Stili", [
  ("laser_circus", "Laser Circus", "Lazer Sirki", "Fourteen beams of light bend through the air after your enemies.", "On dört ışın havada kıvrılarak düşmanlarının peşine düşer.", 300, 100, 75),
  ("thunder_cloud", "Thunder Cloud Inner Wave", "Fırtına Bulutu", "A storm cloud gathers over the spot you look at and strikes whoever is under it.", "Baktığın yerin üstünde fırtına bulutu toplanır, altındakilere yıldırım yağdırır.", 900, 450, 400),
  ("black_panther", "Black Panther", "Kara Panter", "A panther of black lightning runs your target down and bursts on it.", "Kara yıldırımdan bir panter hedefine koşar ve üstünde patlar.", 1400, 800, 750)]),
 ("bakuton", "Bakuton (Explosion Release)", "Bakuton (Patlama Stili)", ["EARTH", "LIGHTNING"], "Explosion Release", "Patlama Stili", [
  ("landmine_fist", "Landmine Fist", "Mayın Yumruğu", "One stride and a fist that explodes on whoever it meets.", "Tek hamlede hedefin dibine girer ve yumruğun değdiği yerde patlar.", 200, 75, 60),
  ("ground_blast", "Ground Blast", "Yer Patlaması", "Explosions race away from you along the ground.", "Yer boyunca önüne doğru peş peşe patlamalar koşar.", 550, 350, 300),
  ("explosion_wave", "Explosion Wave", "Patlama Dalgası", "Three rings of explosions spread out from where you stand.", "Durduğun yerden dışarı doğru üç halka patlama yayılır.", 1500, 750, 700)]),
 ("shakuton", "Shakuton (Scorch Release)", "Shakuton (Kavurma Stili)", ["FIRE", "WIND"], "Scorch Release", "Kavurma Stili", [
  ("scorch_orbs", "Scorch Orbs", "Kavurucu Küreler", "For 30 seconds three small suns circle you and fly at whoever comes near, drying them out.", "30 saniye boyunca üç küçük güneş çevrende döner; yaklaşanın üstüne uçup suyunu kurutur.", 450, 150, 120),
  ("steaming_murder", "Extremely Steaming Murder", "Aşırı Buharlı Cinayet", "Four orbs close in on the target you look at and boil the water out of the body.", "Dört küre baktığın hedefe kapanır ve bedenindeki suyu buharlaştırır.", 750, 450, 400),
  ("scorching_sun", "Scorching Sun", "Kavuran Güneş", "Raise a great sun and throw it; it withers whoever it passes and bursts over a wide area.", "Dev bir güneş büyütüp fırlatır; yanından geçtiğini kurutur, düştüğü yerde geniş alanda patlar.", 2600, 900, 900)]),
 ("jiton", "Jiton (Magnet Release)", "Jiton (Mıknatıs Stili)", ["WIND", "EARTH"], "Magnet Release", "Mıknatıs Stili", [
  ("iron_drizzle", "Iron Sand Drizzle", "Demir Kum Yağmuru", "Forty needles of iron sand rain on the spot you look at.", "Baktığın yere kırk demir kum iğnesi yağdırır.", 280, 100, 75),
  ("sand_shield", "Shield of Sand", "Kum Kalkanı", "For 30 seconds the sand meets every attack by itself, until it has taken 150 damage.", "30 saniye boyunca kum her saldırının önüne kendi geçer; 150 hasar alınca dağılır.", 600, 300, 250),
  ("sand_coffin", "Sand Binding Coffin", "Kum Tabutu", "The sand closes on the target you look at, holds it and crushes it.", "Kum baktığın hedefin üstüne kapanır, onu tutar ve ezer.", 850, 500, 450),
  ("iron_world", "Iron Sand: World Method", "Demir Kum Dünyası", "A ball of iron sand rises over the spot and bursts into spikes that run everything below through.", "Hedefin üstünde demir kumdan bir küre yükselir, her yöne dikenler salıp altındakileri şişler.", 2600, 950, 950)]),
 ("shoton", "Shoton (Crystal Release)", "Shoton (Kristal Stili)", ["EARTH", "WATER"], "Crystal Release", "Kristal Stili", [
  ("hexagonal_shuriken", "Hexagonal Shuriken", "Altıgen Shuriken", "Twelve spinning crystal shuriken that shatter where they hit.", "Çarptığı yerde parçalanan on iki kristal shuriken fırlatır.", 220, 75, 60),
  ("crystal_prison", "Crystal Prison", "Kristal Hapishane", "The target you look at is locked in crystal for five seconds; then it shatters.", "Baktığın hedefi beş saniye kristale hapseder; sonra kristal onunla birlikte parçalanır.", 650, 350, 300),
  ("crystal_field", "Crystal Field", "Kristal Tarla", "Crystal thorns grow out of the ground all around you and impale whoever stands there.", "Çevrende yerden kristal dikenler fışkırır, üstündekileri şişler ve yerinde tutar.", 1000, 600, 550),
  ("crystal_dragon", "Tearing Crystal Dragon", "Kristal Ejderha", "A dragon of crystal rises and falls on your target.", "Kristalden bir ejderha yükselir ve hedefinin üstüne iner.", 2000, 850, 850)]),
 ("jinton", "Jinton (Dust Release)", "Jinton (Toz Stili)", ["EARTH", "WIND", "FIRE"], "Dust Release", "Toz Stili", [
  ("detachment_cube", "Detachment of the Primitive World", "İlkel Dünyanın Ayrışması", "A cube closes on your target; whoever is inside when it bursts becomes dust. A boss takes a very heavy hit instead.", "Hedefini bir küpün içine alır; patladığında içindekiler toza döner. Bosslar ölmez, çok ağır hasar alır.", 2500, 800, 800),
  ("detachment_beam", "Detachment: Cylinder", "Ayrışma: Silindir", "The same dust as a beam sixty blocks long.", "Aynı tozu altmış blokluk bir ışın hâlinde salar.", 4000, 1200, 1400),
  ("great_cube", "Detachment: Great Cube", "Ayrışma: Dev Küp", "A cube 26 blocks wide erases whoever and whatever is in it.", "26 blok genişliğinde bir küp içindeki herkesi ve her şeyi siler.", 8000, 2000, 2500)]),
 ("swift", "Swift Release", "Hız Stili", ["WIND", "LIGHTNING"], "Swift Release", "Hız Stili", [
  ("shadowless_flight", "Shadowless Flight", "Gölgesiz Uçuş", "Too fast for a shadow: cuts through up to eight enemies around the one you look at and ends behind the last.", "Gölgesi bile yetişemez: baktığın düşmanın çevresindeki sekiz kişiye kadar biçer, sonuncusunun arkasında durursun.", 350, 150, 120),
  ("sonic_step", "Sonic Step", "Ses Üstü Adım", "A step of up to 26 blocks; the thunderclap you leave behind tears up everyone along the way.", "26 bloğa kadar tek adım; arkanda bıraktığın gök gürültüsü yol boyundaki herkesi savurur.", 600, 400, 350),
  ("hundred_afterimages", "Hundred Afterimages", "Yüz Ardıl Görüntü", "For 20 seconds the next eight attacks hit only an afterimage, and you stand behind the attacker.", "20 saniye boyunca gelen sekiz saldırı yalnız ardıl görüntüne değer, sen saldıranın arkasında belirirsin.", 1500, 800, 750)]),
 ("koton", "Koton (Plasma Release)", "Koton (Plazma Stili)", ["FIRE", "LIGHTNING"], "Plasma Release", "Plazma Stili", [
  ("plasma_lances", "Plasma Lances", "Plazma Mızrakları", "Six lances of plasma go through everyone in line and burst where they stop.", "Altı plazma mızrağı sıradaki herkesi delip geçer, durduğu yerde patlar.", 350, 150, 120),
  ("closing_halo", "Closing Halo", "Daralan Hale", "A ring of plasma closes around the spot you look at: whoever touches it is burned and thrown back inside.", "Baktığın yerin çevresinde plazmadan bir halka daralır; değeni yakar ve içeri geri savurur.", 900, 450, 400),
  ("sky_pillar", "Pillar of the Sky", "Gök Sütunu", "For six seconds a pillar of plasma falls from the sky and follows where you look.", "Altı saniye boyunca gökten bir plazma sütunu iner ve baktığın yeri takip eder.", 2600, 900, 900)]),
]
