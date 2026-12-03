"""The fourth, character-specific technique of every NPC (on top of its three authored ones and the shared
nature jutsu). Edit the table, then run: python make_signatures.py

Writes src/main/java/.../NpcSignatureCatalog.java (key -> kind, theme) and the en_us / tr_tr names under
text.naruto_shinobi_nations.npc_signature.<key>.
Kinds: BARRAGE, BIG_SHOT, BLAST, NOVA, BIND, DASH, HEAL, BUFF, DRAIN, GENJUTSU, PULL (see NpcSignatureJutsu).
Themes: NpcJutsuVisualCatalog.Theme names.
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))

ROWS = """
naruto|Sage Art: Massive Rasengan Barrage|Sennin Sanatı: Dev Rasengan Yağmuru|BARRAGE|WIND
sasuke|Kirin|Kirin|BLAST|LIGHTNING
sakura|Strength of a Hundred Seal|Yüz Gücü Mührü|HEAL|CHAKRA
kakashi|Purple Lightning|Mor Şimşek|BIG_SHOT|LIGHTNING
minato|Body Flicker Rasengan|Ani Geçiş Rasengan|DASH|CHAKRA
tsunade|Creation Rebirth|Yaratılış Yeniden Doğuşu|HEAL|CHAKRA
jiraiya|Toad Mouth Bind|Kurbağa Ağzı Bağı|BIND|EARTH
hinata|Eight Trigrams Vacuum Wall Palm|Sekiz Trigram Vakum Duvarı|NOVA|WIND
neji|Eight Trigrams Vacuum Palm|Sekiz Trigram Vakum Avucu|BIG_SHOT|WIND
rock_lee|Morning Peacock|Sabah Tavuskuşu|DASH|FIRE
shikamaru|Shadow Gathering|Gölge Toplama|BIND|SHADOW
choji|Calorie Control: Butterfly Mode|Kalori Kontrolü: Kelebek Modu|BUFF|CHAKRA
ino|Mind Body Disturbance|Zihin Beden Bozma|GENJUTSU|MIND
shino|Secret Insect Sphere|Gizli Böcek Küresi|DRAIN|INSECT
kiba|Fang Over Fang|Diş Üstüne Diş|DASH|CHAKRA
tenten|Twin Rising Dragons|İkiz Yükselen Ejderhalar|BARRAGE|WEAPON
sai|Super Beast Imitating Drawing: Ink Wolves|Süper Canavar Çizimi: Mürekkep Kurtları|BARRAGE|SHADOW
iruka|Substitution Counter|Yer Değiştirme Karşılığı|DASH|CHAKRA
hashirama|Sage Art: Wood Release Healing|Sennin Sanatı: Ahşap İyileştirme|HEAL|WOOD
tobirama|Water Formation Wall|Su Oluşum Duvarı|NOVA|WATER
hiruzen|Fire Release: Great Flame Bomb|Ateş Stili: Büyük Alev Bombası|BLAST|FIRE
shisui|Shisui's Body Flicker Clones|Shisui'nin Ani Geçiş Klonları|DASH|CHAKRA
gaara|Absolute Sand Shield|Mutlak Kum Kalkanı|BUFF|SAND
temari|Summoning: Blade Dance|Çağırma: Kesici Dans|BLAST|WIND
kankuro|Black Secret Technique: Salamander|Kara Gizli Teknik: Semender|BUFF|POISON
chiyo|One's Own Life Reincarnation|Kendi Hayatıyla Diriltme|HEAL|CHAKRA
baki|Wind Release: Rain of Wind Blades|Rüzgâr Stili: Rüzgâr Bıçağı Yağmuru|BARRAGE|WIND
matsuri|Jōhyō Chain Snare|Jōhyō Zincir Tuzağı|PULL|WEAPON
ebizo|Medical Antidote Burst|Panzehir Patlaması|HEAL|POISON
zabuza|Hidden Mist: Silent Killing|Gizli Sis: Sessiz Öldürme|DASH|WATER
haku|Ice Release: Swallow Snowstorm|Buz Stili: Kırlangıç Kar Fırtınası|BARRAGE|ICE
mei|Boil Release: Skilled Mist|Kaynama Stili: Usta Sis|BLAST|WATER
suigetsu|Water Release: Great Water Arm|Su Stili: Dev Su Kolu|BIG_SHOT|WATER
karin|Healing Bite|Şifa Isırığı|HEAL|CHAKRA
jugo|Sage Transformation Fist|Sennin Dönüşüm Yumruğu|BLAST|EARTH
killer_b|Tailed Beast Bomb|Kuyruklu Canavar Bombası|BIG_SHOT|CHAKRA
raikage|Lightning Release: Liger Bomb|Yıldırım Stili: Liger Bombası|DASH|LIGHTNING
darui|Storm Release: Laser Circus Rain|Fırtına Stili: Lazer Sirki Yağmuru|BARRAGE|LIGHTNING
c|Lightning Release: Flash Pillar Blind|Yıldırım Stili: Işık Sütunu Körlüğü|GENJUTSU|LIGHTNING
omoi|Lightning Release: Black Panther Strike|Yıldırım Stili: Kara Panter Darbesi|BIG_SHOT|LIGHTNING
karui|Lightning Release: Thunderbolt Kick|Yıldırım Stili: Gök Gürültüsü Tekmesi|DASH|LIGHTNING
samui|Lightning Release: Chakra Sword Flash|Yıldırım Stili: Chakra Kılıcı Parıltısı|DASH|LIGHTNING
atsui|Fire Release: Burning Ash Cloud|Ateş Stili: Yanan Kül Bulutu|BLAST|FIRE
mabui|Heavenly Transfer: Rescue|Göksel Aktarım: Kurtarma|HEAL|CHAKRA
dodai|Rubber Release: Rubber Wall Rebound|Kauçuk Stili: Kauçuk Duvar Sekmesi|NOVA|EARTH
motoi|Sensory Chakra Disruption|Algı Chakra Bozumu|DRAIN|LIGHTNING
yugito_nii|Two Tails Blue Flame Burst|İki Kuyruk Mavi Alev Patlaması|BLAST|FIRE
mu|Dust Release: Detachment Wave|Toz Stili: Ayrılma Dalgası|BIG_SHOT|CRYSTAL
onoki|Earth Release: Added Weight Rock|Toprak Stili: Ağırlık Kayası|BIND|EARTH
kurotsuchi|Lava Release: Quicklime Prison|Lav Stili: Sönmemiş Kireç Hapsi|BIND|EARTH
akatsuchi|Earth Release: Rock Golem Guard|Toprak Stili: Kaya Golem Muhafızı|BUFF|EARTH
kitsuchi|Earth Release: Mountain Smash|Toprak Stili: Dağ Ezişi|BLAST|EARTH
roshi|Lava Chakra Mode|Lav Chakra Modu|BUFF|FIRE
orochimaru|Eight Branches Technique|Sekiz Dal Tekniği|BIND|POISON
kabuto|Sage Mode: Inorganic Reanimation|Sennin Modu: İnorganik Canlandırma|BIND|EARTH
madara|Limbo: Border Jail|Limbo: Sınır Hapsi|BLAST|SHADOW
itachi|Izanami|İzanami|GENJUTSU|SHADOW
kisame|Water Prison Shark Dance|Su Hapishanesi Köpekbalığı Dansı|DRAIN|WATER
deidara|C4 Karura|C4 Karura|BLAST|CLAY
sasori|Red Secret Technique: Hundred Puppets|Kızıl Gizli Teknik: Yüz Kukla|BARRAGE|POISON
hidan|Ritual: Self Curse|Ritüel: Kendini Lanetleme|DRAIN|SHADOW
kakuzu|Earth Grudge Fear Threads|Toprak Kini Korku İplikleri|DRAIN|EARTH
pain|Preta Path Absorption|Preta Yolu Emişi|DRAIN|CHAKRA
konan|Paper Person of God|Tanrının Kâğıt Kişisi|BARRAGE|CHAKRA
obito|Wood Release: Cutting Technique|Ahşap Stili: Kesme Tekniği|BIG_SHOT|WOOD
zetsu|Spore Technique|Spor Tekniği|DRAIN|WOOD
might_guy|Dynamic Entry|Dinamik Giriş|DASH|FIRE
asuma_sarutobi|Wind Release: Chakra Blade Cross|Rüzgâr Stili: Chakra Bıçağı Çaprazı|DASH|WIND
kurenai_yuhi|Genjutsu: Sly Mind Affect|Genjutsu: Kurnaz Zihin Etkisi|GENJUTSU|MIND
yamato|Wood Release: Wood Clone|Ahşap Stili: Ahşap Klon|BUFF|WOOD
danzo_shimura|Izanagi|İzanagi|HEAL|SHADOW
konohamaru_sarutobi|Small Rasenshuriken|Küçük Rasenshuriken|BIG_SHOT|WIND
shizune|Poison Mist Antidote|Zehir Sisi Panzehiri|HEAL|POISON
anko_mitarashi|Striking Shadow Snakes Bind|Saldıran Gölge Yılanları Bağı|BIND|POISON
ibiki_morino|Interrogation Pressure|Sorgu Baskısı|GENJUTSU|MIND
genma_shiranui|Poison Senbon Point|Zehirli Senbon Noktası|BIG_SHOT|POISON
aoba_yamashiro|Crow Genjutsu|Karga Genjutsusu|GENJUTSU|SHADOW
ebisu|Elite Tutor's Counter|Seçkin Öğretmen Karşılığı|DASH|CHAKRA
hanabi_hyuga|Gentle Step Lion Rush|Yumuşak Adım Aslan Hücumu|DASH|CHAKRA
hiashi_hyuga|Eight Trigrams Revolving Heaven|Sekiz Trigram Dönen Cennet|NOVA|CHAKRA
choza_akimichi|Human Bullet Tank|İnsan Mermi Tankı|DASH|EARTH
inoichi_yamanaka|Mind Reading|Zihin Okuma|DRAIN|MIND
shikaku_nara|Shadow Imitation Shuriken|Gölge Taklidi Shurikeni|BIND|SHADOW
tsume_inuzuka|Wild Dog Pack Roar|Vahşi Köpek Sürüsü Kükremesi|NOVA|CHAKRA
hana_inuzuka|Haimaru Brothers Bite|Haimaru Kardeşlerin Isırığı|BARRAGE|CHAKRA
torune_aburame|Rinkaichū Poison Touch|Rinkaichū Zehirli Dokunuş|DRAIN|POISON
fu_yamanaka|Mind Clone Switch|Zihin Klonu Değişimi|GENJUTSU|MIND
izumo_kamizuki|Water Release: Starch Syrup Trap|Su Stili: Nişasta Şurubu Tuzağı|BIND|WATER
kotetsu_hagane|Shell Mace Crush|Kabuk Topuzu Ezişi|BLAST|WEAPON
raido_namiashi|Black Sword Curse Mark|Kara Kılıç Lanet İzi|DRAIN|POISON
iwashi_tatami|Hidden Shadow Kunai|Gizli Gölge Kunaisi|BARRAGE|WEAPON
yugao_uzuki|Dance of the Crescent Moon|Hilal Ay Dansı|DASH|WEAPON
moegi_kazamatsuri|Wood Release: Rising Wall|Ahşap Stili: Yükselen Duvar|NOVA|WOOD
udon_ise|Water Release: Water Shield|Su Stili: Su Kalkanı|BUFF|WATER
kushina_uzumaki|Chakra Chain Barrier Prison|Chakra Zinciri Bariyer Hapsi|BIND|CHAKRA
hanzo|Salamander Poison Breath|Semender Zehirli Nefesi|BLAST|POISON
yahiko|Rain Leader's Charge|Yağmur Liderinin Hücumu|DASH|WATER
chojuro|Hiramekarei Unleashed|Hiramekarei Serbest|BIG_SHOT|WATER
ao|Byakugan Chakra Sense Cut|Byakugan Algı Kesmesi|DRAIN|WATER
yagura_karatachi|Three Tails Vortex|Üç Kuyruk Girdabı|BLAST|WATER
utakata|Soap Bubble: Sleep Bubbles|Sabun Baloncuğu: Uyku Baloncukları|GENJUTSU|WATER
mangetsu_hozuki|Hydrification Counter|Su Bedeni Karşılığı|BUFF|WATER
ameyuri_ringo|Kiba Thunder Fang|Kiba Gök Gürültüsü Dişi|BIG_SHOT|LIGHTNING
fuguki_suikazan|Needle Hair Armor|İğne Saç Zırhı|BUFF|WATER
jinin_akebino|Kabutowari Pull Strike|Kabutowari Çekiş Darbesi|PULL|WEAPON
kushimaru_kuriarare|Nuibari Stitch Bind|Nuibari Dikiş Bağı|BIND|WEAPON
jinpachi_munashi|Shibuki Chain Explosion|Shibuki Zincirleme Patlama|BLAST|FIRE
raiga_kurosuki|Lightning Release: Thunder Gate|Yıldırım Stili: Yıldırım Kapısı|BLAST|LIGHTNING
rasa|Gold Dust Coffin|Altın Toz Tabutu|BIND|SAND
pakura|Scorch Release: Steaming Murder|Kavurma Stili: Buhar Cinayeti|BIG_SHOT|FIRE
yashamaru|Sacrificial Embrace|Fedakâr Kucaklama|HEAL|CHAKRA
han|Steam Armored Rush|Buhar Zırhlı Hücum|DASH|FIRE
fu_takigakure|Hiding in Scales: Blinding Powder|Pul Gizlenmesi: Kör Eden Toz|GENJUTSU|INSECT
kinkaku|Nine Tails Chakra Cloak|Dokuz Kuyruk Chakra Pelerini|BUFF|FIRE
ginkaku|Amber Purifying Pot Seal|Kehribar Arındırma Testisi Mührü|DRAIN|CHAKRA
mifune|Iai: Sky Severing|İai: Gök Kesen|DASH|WEAPON
okisuke|Samurai Line Charge|Samuray Saf Hücumu|DASH|WEAPON
urakaku|Naginata Whirlwind|Naginata Kasırgası|NOVA|WIND
kimimaro|Ten-Finger Drilling Bullets|On Parmak Delici Mermiler|BARRAGE|CRYSTAL
guren|Crystal Release: Hexagonal Prison|Kristal Stili: Altıgen Hapis|BIND|CRYSTAL
yukimaru|Three Tails Command|Üç Kuyruk Emri|BLAST|WATER
sora|Fox Fire Claw|Tilki Ateşi Pençesi|DASH|FIRE
hotaru|Forbidden Seal Release|Yasak Mühür Çözümü|BUFF|CHAKRA
chiriku|Wind Release: Monk's Prayer Gust|Rüzgâr Stili: Keşiş Dua Rüzgârı|NOVA|WIND
kazuma|Earth Release: Temple Quake|Toprak Stili: Tapınak Sarsıntısı|BLAST|EARTH
fuka|Hair Thread Bind|Saç İpliği Bağı|BIND|CHAKRA
fudo|Earth Release: Armored Charge|Toprak Stili: Zırhlı Hücum|DASH|EARTH
fuen|Talisman Cage|Tılsım Kafesi|BIND|CHAKRA
gozu|Water Release: Wild Water Wave|Su Stili: Vahşi Su Dalgası|NOVA|WATER
rinji|Bat Echo Confusion|Yarasa Yankısı Şaşkınlığı|GENJUTSU|WIND
ajisai|Animal Path Summon Strike|Hayvan Yolu Çağrı Saldırısı|BLAST|CHAKRA
shigure|Umbrella Senbon Rain|Şemsiye Senbon Yağmuru|BARRAGE|WEAPON
baiu|Water Release: Rain Needles|Su Stili: Yağmur İğneleri|BARRAGE|WATER
midare|Umbrella Spin Strike|Dönen Şemsiye Darbesi|DASH|WEAPON
dosu_kinuta|Melody Arm Resonance|Melodi Kolu Rezonansı|GENJUTSU|WIND
zaku_abumi|Wind Release: Decapitating Air Waves|Rüzgâr Stili: Kafa Kesen Hava Dalgaları|BIG_SHOT|WIND
kin_tsuchi|Bell Sound Genjutsu|Çan Sesi Genjutsusu|GENJUTSU|MIND
yoroi_akado|Chakra Absorption Grip|Chakra Emme Kavrayışı|DRAIN|CHAKRA
misumi_tsurugi|Flexible Body Bind|Esnek Beden Bağı|BIND|CHAKRA
aoi_rokusho|Raijin Pierce|Raijin Delişi|BIG_SHOT|LIGHTNING
idate_morino|Swift Release Dash|Hız Stili Atılışı|DASH|WIND
ranmaru|Red Eye Guidance|Kırmızı Göz Rehberliği|BUFF|MIND
sumaru|Mystical Peacock Burst|Gizemli Tavuskuşu Patlaması|BLAST|CHAKRA
natsuhi|Peacock Feather Barrier|Tavuskuşu Tüyü Bariyeri|BUFF|CHAKRA
shira|Seven Heavenly Breaths Strike|Yedi Göksel Nefes Darbesi|DASH|WIND
yome|Water Mirror Reflection|Su Aynası Yansıması|BUFF|WATER
renjiro_kagemori|Shadow Glass Prison|Gölge Cam Hapsi|BIND|SHADOW
aika_hoshizora|Falling Star Meteor|Kayan Yıldız Meteoru|BIG_SHOT|CHAKRA
daigo_arashiba|Storm Release: Thunder Spear|Fırtına Stili: Gök Gürültüsü Mızrağı|BIG_SHOT|LIGHTNING
meiha_suzukaze|Wind Bell Lullaby|Rüzgâr Çanı Ninnisi|GENJUTSU|WIND
kuroha_tsukishiro|Lunar Eclipse Slash|Ay Tutulması Kesmesi|DASH|SHADOW
genzan_iwagane|Basalt Mountain Fall|Bazalt Dağ Düşüşü|BLAST|EARTH
sazanami_hozuki|Riptide Pull|Dalga Akıntısı Çekişi|PULL|WATER
kohaku_aburame|Amber Hive Drain|Kehribar Kovan Emişi|DRAIN|INSECT
reina_nara|Shadow Moth Sleep|Gölge Güvesi Uykusu|GENJUTSU|SHADOW
tetsuma_sarutobi|Monkey King Staff Smash|Maymun Kral Asa Ezişi|BLAST|FIRE
ayame_kaguya|Bone Spine Rain|Kemik Diken Yağmuru|BARRAGE|CRYSTAL
haruka_uzumori|Sealing Spiral Prison|Mühür Sarmalı Hapsi|BIND|CHAKRA
raizen_kurogane|Magnet Release: Iron Pull|Mıknatıs Stili: Demir Çekişi|PULL|LIGHTNING
namiha_yuki|Ice Release: Frozen Lotus Prison|Buz Stili: Donmuş Lotus Hapsi|BIND|ICE
kaito_senju|Wood Release: Healing Sapling|Ahşap Stili: İyileştiren Fidan|HEAL|WOOD
miori_kamizuru|Bee Swarm Venom|Arı Sürüsü Zehri|DRAIN|INSECT
taiga_inuzuka|Frost Wolf Howl|Ayaz Kurt Uluması|NOVA|ICE
reika_uchiha|Uchiha Flame Genjutsu|Uchiha Alev Genjutsusu|GENJUTSU|FIRE
hozan_fuma|Fuma Wire Snare|Fuma Tel Tuzağı|PULL|WEAPON
seiran_ketsuryu|Blood Release: Crimson Drain|Kan Stili: Kızıl Emiş|DRAIN|FIRE
leaf_genin|Shuriken Shadow Clone|Shuriken Gölge Klonu|BARRAGE|WEAPON
leaf_chunin|Leaf Hurricane|Yaprak Kasırgası|NOVA|WIND
leaf_jonin|Shadow Clone Feint|Gölge Klon Aldatması|DASH|CHAKRA
sand_genin|Sand Clone Feint|Kum Klonu Aldatması|DASH|SAND
sand_chunin|Quicksand Bind|Bataklık Kum Bağı|BIND|SAND
sand_jonin|Desert Sandstorm|Çöl Kum Fırtınası|BLAST|SAND
mist_genin|Water Clone Feint|Su Klonu Aldatması|DASH|WATER
mist_chunin|Water Release: Water Trumpet|Su Stili: Su Borusu|BIG_SHOT|WATER
mist_jonin|Water Release: Exploding Water Shockwave|Su Stili: Patlayan Su Şok Dalgası|NOVA|WATER
cloud_genin|Lightning Release: Thunder Clap|Yıldırım Stili: Gök Gürültüsü Alkışı|NOVA|LIGHTNING
cloud_chunin|Lightning Release: Chain Lightning|Yıldırım Stili: Zincir Şimşek|BARRAGE|LIGHTNING
cloud_jonin|Lightning Release: False Darkness|Yıldırım Stili: Sahte Karanlık|BIG_SHOT|LIGHTNING
stone_genin|Earth Release: Mud Wall Shove|Toprak Stili: Çamur Duvarı İtişi|NOVA|EARTH
stone_chunin|Earth Release: Swamp of the Underworld|Toprak Stili: Yeraltı Bataklığı|BIND|EARTH
stone_jonin|Earth Release: Earth Flow Spears|Toprak Stili: Toprak Akış Mızrakları|BLAST|EARTH
anbu|Assassination Technique|Suikast Tekniği|DASH|SHADOW
rogue_ninja|Smoke Bomb Escape|Duman Bombası Kaçışı|GENJUTSU|CHAKRA
mission_broker|Bribe of Ryo|Ryo Rüşveti|BUFF|CHAKRA
"""

KINDS = {"BARRAGE", "BIG_SHOT", "BLAST", "NOVA", "BIND", "DASH", "HEAL", "BUFF", "DRAIN", "GENJUTSU", "PULL"}
THEMES = {"FIRE", "WATER", "WIND", "LIGHTNING", "EARTH", "WOOD", "SHADOW", "MIND", "POISON", "SAND", "ICE",
          "CRYSTAL", "INSECT", "WEAPON", "CLAY", "CHAKRA"}


def rows():
    out = []
    for line in ROWS.strip().splitlines():
        key, en, tr, kind, theme = [p.strip() for p in line.split("|")]
        assert kind in KINDS and theme in THEMES, line
        out.append((key, en, tr, kind, theme))
    keys = [r[0] for r in out]
    assert len(keys) == len(set(keys)), "duplicate key"
    return out


def main():
    table = rows()
    java = os.path.join(ROOT, "src", "main", "java", "org", "narutoshinobinations", "mod", "NpcSignatureCatalog.java")
    body = ",\n".join('        "%s|%s|%s"' % (k, kind, theme) for k, _, _, kind, theme in table)
    with open(java, "w", encoding="utf-8") as f:
        f.write("package org.narutoshinobinations.mod;\n\n"
                "/** Generated by assets-source/npc-signatures/make_signatures.py; edit the table there. */\n"
                "final class NpcSignatureCatalog {\n"
                "    static final String[] ROWS = {\n" + body + "\n    };\n\n"
                "    private NpcSignatureCatalog() {\n    }\n}\n")
    for lang, column in (("en_us", 1), ("tr_tr", 2)):
        p = os.path.join(ROOT, "src", "main", "resources", "assets", "naruto_shinobi_nations", "lang", lang + ".json")
        data = json.load(open(p, encoding="utf-8"))
        for row in table:
            data["text.naruto_shinobi_nations.npc_signature." + row[0]] = row[column]
        data["text.naruto_shinobi_nations.message.npc_signature_cast"] = \
            "%1$s: %2$s!" if lang == "en_us" else "%1$s: %2$s!"
        with open(p, "w", encoding="utf-8") as f:
            f.write(json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    print(len(table), "signatures written")


if __name__ == "__main__":
    main()
