"""The story "Unutulan Shinobi" (HIKAYE_UNUTULAN_SHINOBI.md): every scene, line and choice in one place.

Run: python assets-source/story/story.py <project root>
Writes src/main/resources/data/naruto_shinobi_nations/story/scenes.json (read by StoryScenes.java) and puts every
line into the Turkish and English lang files as text.naruto_shinobi_nations.story.* (old story keys are replaced).

A scene: who speaks each line (narrator, whisper, you, hana, raijin, guard_<village>), its choices (each with a
next scene and things it does), "do" (run when the scene is shown), "after" and "next" (when a scene without
choices is read to the end). Line text may hold %name% (the name the player gave). A line with cut=True cuts the
page before it off half-written: Fısıltı breaking in.
"""
import json
import os
import sys

S = {}
NOTES_TR, NOTES_EN = {}, {}


def scene(sid, lines, choices=None, next=None, do=None, after=None, mode="normal", music="", timer=0, default=""):
    S[sid] = dict(lines=lines, choices=choices or [], next=next or "", do=do or [], after=after or [], mode=mode,
                  music=music, timer=timer, default=default)


def L(who, tr, en, cut=False):
    return dict(who=who, tr=tr, en=en, cut=cut)


def C(cid, tr, en, next="", do=None, remember=False, cond=""):
    return dict(id=cid, tr=tr, en=en, next=next, do=do or [], remember=remember, cond=cond)


# ------------------------------------------------------------------ the start: the armband asks

scene("start_ask", [
    L("narrator", "Kol bandının üstündeki kırmızı mühür, tenine değdiği anda ısınıyor.",
      "The red seal on the armband warms the moment it touches your skin."),
    L("narrator", "Hafızanın ötesinde bir hikaye var. Onu yaşamak ister misin?",
      "There is a story beyond your memory. Do you want to live it?"),
], choices=[
    C("story", "Hikayeyle başla", "Begin with the story", do=["begin"]),
    C("free", "Serbest oyna", "Play freely", do=["free"]),
])

# ------------------------------------------------------------------ chapter 0: the waking

scene("ch0_wake", [
    L("narrator", "Karanlık. Sonra damlayan su sesi. Taş, sırtına soğuk soğuk değiyor.",
      "Darkness. Then the sound of dripping water. Stone, cold against your back."),
    L("narrator", "Gözlerini açıyorsun. Bir mağaradasın. Nasıl geldiğini, kim olduğunu... hiçbir şeyi hatırlamıyorsun.",
      "You open your eyes. A cave. How you came here, who you are... you remember nothing."),
    L("narrator", "Sol kolunda kırmızı bir mühür yanıp sönüyor. Kalbinle aynı ritimde.",
      "A red seal pulses on your left arm. In time with your heart."),
    L("whisper", "Günaydın. Ya da iyi geceler. İkisini de bilmiyorsun, değil mi?",
      "Good morning. Or good night. You know neither, do you?"),
    L("whisper", "Korkma. Ben senin... şey... nasıl desem... senin en küçük",
      "Don't be afraid. I am your... well... how to put it... your littlest"),
    L("whisper", "Neyse. Sonra konuşuruz. Biri geliyor.", "Never mind. Later. Someone is coming.", cut=True),
], music="cave", after=["spawn_hana", "stage:ch0_hana", "objective:talk_hana"])

scene("ch0_hana", [
    L("hana", "Kımıldama! ...Tamam, tamam. Silahım yok. Sen yaralı mısın?",
      "Don't move! ...All right, all right. I'm unarmed. Are you hurt?"),
    L("hana", "Ot toplarken yağmura yakalandım, buraya sığındım. Seni de şu taşın üstünde buldum. Ne zamandır buradasın?",
      "I was caught in the rain gathering herbs and took shelter here. And I found you on that stone. How long have you been here?"),
    L("narrator", "Cevap vermek istiyorsun ama aklında tek bir kelime yok.",
      "You want to answer, but there is not a single word in your head."),
    L("hana", "Adın ne bari?", "Your name, at least?"),
], choices=[
    C("own", "Adım... %name%.", "My name is... %name%.", next="ch0_hana2", do=["name:own"]),
    C("lost", "Bilmiyorum.", "I don't know.", next="ch0_hana2", do=["name:lost"]),
    C("seal", "(Sus ve koluna bak)", "(Say nothing, look at your arm)", next="ch0_hana2", do=["name:lost", "flag:showed_seal"]),
], music="cave")

scene("ch0_hana2", [
    L("hana", "%name%... Tamam. Ben Hana. Hana Kurogane. Gezgin bir şifacıyım; köyden köye ot toplar, yara sararım.",
      "%name%... All right. I'm Hana. Hana Kurogane. A wandering healer; I gather herbs and bind wounds, village to village."),
    L("hana", "O kolundaki şey... Hiç böyle bir mühür görmedim. Kanıyor mu? Hayır... ışık saçıyor.",
      "That thing on your arm... I've never seen a seal like it. Is it bleeding? No... it's glowing."),
    L("hana", "Bir de yüzün... Yara izi yok ama tuhaf. Sanki sana ait değilmiş gibi duruyor. Neyse, boş ver.",
      "And your face... no scar, but strange. As if it didn't belong to you. Never mind."),
    L("whisper", "Haklı. Bu yüz senin değil. Ama bunu ona söyleme; insanlar korktukları şeyi yakarlar.",
      "She's right. This face isn't yours. But don't tell her; people burn what they fear."),
    L("hana", "Buradan çıkalım. Dışarıda bir kavşak var; beş köyün yolu orada ayrılır. Biri seni tanıyordur.",
      "Let's get out of here. There's a crossroads outside; the roads to the five villages part there. Someone must know you."),
], music="cave", after=["stage:ch0_exit", "objective:leave_cave", "hana_follow"])

scene("ch0_ambush", [
    L("narrator", "Mağaradan çıkar çıkmaz bir kunai yanağını sıyırıp geçiyor.",
      "The moment you step out of the cave a kunai grazes your cheek."),
    L("narrator", "Ağaçların arasından bir ninja çıkıyor. Tek kelime etmiyor. Gözleri sende; yorgun, aç ve nefret dolu.",
      "A shinobi steps out from the trees. He says not a word. His eyes are on you; tired, hungry and full of hate."),
    L("narrator", "Sanki seni uzun zamandır bekliyormuş gibi.", "As if he had been waiting for you a long time."),
    L("hana", "Arkamda kal! ...Hayır, dur. Sen dövüşebilirsin. Ellerin hatırlıyor, görüyorum.",
      "Stay behind me! ...No, wait. You can fight. Your hands remember, I can see it."),
    L("whisper", "Haklı. Ellerin hatırlıyor. Bırak da onlar konuşsun.",
      "She's right. Your hands remember. Let them do the talking."),
], music="tension", after=["spawn_raijin", "stage:ch0_fight", "objective:defeat_raijin"])

scene("ch0_hana_saves", [
    L("hana", "Yeter!", "Enough!"),
    L("narrator", "Hana'nın avucundan yeşil bir ışık yayılıyor; yaraların kapanıyor.",
      "A green light spreads from Hana's palm; your wounds close."),
    L("hana", "Bir kez daha düşersen seni taşıyamam. Dikkat et!", "Fall again and I can't carry you. Careful!"),
], music="tension")

scene("ch0_raijin_down", [
    L("narrator", "Raijin dizlerinin üstüne çöküyor. Nefes nefese, elleri titriyor.",
      "Raijin drops to his knees, gasping, his hands shaking."),
    L("narrator", "Sana bakıyor. Bir şey söyleyecek gibi oluyor, sonra dişlerini sıkıp susuyor.",
      "He looks at you. He seems about to say something, then clenches his teeth and stays silent."),
    L("whisper", "Bitir onu. Sana yeniden zarar vermesine izin verme. Seni korumaya çalışıyorum.", "Finish him. Don't let him hurt you again. I'm trying to protect you."),
    L("hana", "Yapma. O artık savunmasız.", "Don't. He's defenceless now."),
], choices=[
    C("spare", "Bağışla", "Spare him", next="ch0_spared", do=["light:1", "flag:raijin_spared", "raijin_flee"], remember=True),
    C("kill", "Bitir", "Finish him", next="ch0_killed", do=["shadow:1", "flag:raijin_killed", "raijin_kill"], remember=True),
    C("ask", "Kimsin sen? Konuş!", "Who are you? Talk!", next="ch0_asked", do=["flag:raijin_asked", "raijin_flee"], remember=True),
], music="tension", timer=12, default="kill")

scene("ch0_spared", [
    L("narrator", "Ninja bir süre sana bakıyor. Gözlerindeki nefret bir an şaşkınlığa dönüyor. Hiçbir şey söylemiyor.",
      "The shinobi stares at you a while. For a moment the hate in his eyes turns to bewilderment. He says nothing."),
    L("narrator", "Raijin ağaçların arasında kayboluyor.", "Raijin vanishes among the trees."),
    L("hana", "Doğru olanı yaptın. Sanırım.", "You did the right thing. I think."),
    L("whisper", "Pişman olacaksın. Ama belki bu sefer değil.", "You'll regret it. But maybe not this time."),
], next="ch0_end")

scene("ch0_killed", [
    L("narrator", "Raijin yere yığılıyor. Kolundaki mühür bir anlığına sıcak bir nabız atıyor, sanki hoşuna gitmiş gibi.",
      "Raijin crumples. The seal on your arm gives one warm pulse, as if it liked that."),
    L("hana", "...Bunu yapmak zorunda değildin.", "...You didn't have to do that."),
    L("whisper", "Zorundaydın. Hatırlayınca anlayacaksın.", "You did. You'll understand when you remember."),
], next="ch0_end")

scene("ch0_asked", [
    L("narrator", "Ninja cevap vermiyor. Yalnızca yere tükürüyor ve gözlerini senden ayırmıyor.",
      "The shinobi doesn't answer. He only spits on the ground and keeps his eyes on you."),
    L("narrator", "Bir duman bombası patlıyor. Duman dağıldığında Raijin gitmiş.",
      "A smoke bomb bursts. When it clears, Raijin is gone."),
    L("hana", "Kimdi o? Neden tek kelime etmedi?", "Who was that? Why didn't he say a word?"),
    L("whisper", "Kim bilir. Dünya seni sevmeyen insanlarla dolu. Neyse ki ben varım.", "Who knows. The world is full of people who don't love you. Luckily you have me."),
], next="ch0_end")

scene("ch0_end", [
    L("hana", "Kavşak şu yönde. Şimdilik yanında geleceğim. Ama bir şey söyleyeyim, %name%: o adam sana seni tanıyormuş gibi baktı.",
      "The crossroads is that way. I'll come with you, for now. But let me say one thing, %name%: that man looked at you as if he knew you."),
    L("hana", "Al, bu benim haritam. Gideceğimiz yerleri üstüne işaretledim; yolu yürüyerek bulacağız.",
      "Here, this is my map. I've marked the places we'll go; we'll find the way on foot."),
    L("narrator", "(Hana'nın Haritası'na sağ tıklarsan büyük harita açılır: hikayenin seni beklediği yerler işaretli.)",
      "(Right-click Hana's Map to open the big map: the places the story waits for you are marked.)"),
], music="explore", after=["stage:ch1_road", "objective:crossroads", "give_map"])

# ------------------------------------------------------------------ chapter 1: five roads

scene("ch1_crossroads", [
    L("narrator", "Taş bir direk. Üstüne beş yön, beş köy adı oyulmuş. Altıncı bir ad daha var; birisi onu bıçakla kazıyıp silmiş.",
      "A stone post. Five directions, five village names carved into it. There is a sixth name too; someone scraped it away with a knife."),
    L("hana", "Yaprak, Kum, Sis, Bulut, Taş. Hangisine gidersek gidelim, birileri sana bakıp bir şey hatırlayacak.",
      "Leaf, Sand, Mist, Cloud, Stone. Wherever we go, someone will look at you and remember something."),
    L("whisper", "Hangisinde bir ölü gömdüğümüzü merak ediyor musun? Ben ediyorum.",
      "Do you wonder in which one we buried someone? I do."),
    L("hana", "Seç. Ben peşindeyim.", "Choose. I'm right behind you."),
], choices=[
    C("leaf", "Yaprak Köyü", "The Leaf", next="ch1_chosen", do=["travel:leaf"]),
    C("sand", "Kum Köyü", "The Sand", next="ch1_chosen", do=["travel:sand"]),
    C("mist", "Sis Köyü", "The Mist", next="ch1_chosen", do=["travel:mist"]),
    C("cloud", "Bulut Köyü", "The Cloud", next="ch1_chosen", do=["travel:cloud"]),
    C("stone", "Taş Köyü", "The Stone", next="ch1_chosen", do=["travel:stone"]),
], music="explore")

scene("ch1_chosen", [
    L("hana", "Uzun bir yol. Kolundaki mühür... hedefe yaklaştıkça ısınıyor mu?",
      "A long road. The seal on your arm... does it warm as we get closer?"),
    L("narrator", "(Haritada köy işaretli. Yaklaştıkça kolundaki mühür ısınır.)",
      "(The village is marked on the map. The seal on your arm warms as you get closer.)"),
], music="explore", after=["stage:ch1_travel", "objective:travel"])

# ------------------------------------------------------------------ arriving at a village: its Kage and the blue light
# How it hangs together: the night the player woke, a pale blue light began to burn by every village, where no one
# can reach it. Nobody knows who made the seal or who the player is (their face is not their own, so no one can
# recognise them). A Kage sees the seal, knows its KIND from an old archive scroll, notices the light began the day
# the stranger came, does not trust them, and sends them to look: that is how the place gets on the map.

KAGES = {
    "leaf": dict(
        arrive=("Yaprak Köyü'ndeki muhafız kolundaki mührü görünce elini kunaisine götürüyor ve bir işaret çakıyor. Çok geçmeden Hokage'nin kendisi karşına çıkıyor.",
                "The guard in the Leaf sees the seal on your arm, reaches for his kunai and gives a signal. Before long the Hokage herself stands before you."),
        seal=("Bu işareti yalnız bir kez gördüm: arşivdeki çok eski bir parşömende. Yasak bir mühür türü. İnsanın anılarını kilitler. Kimin yaptığını kimse bilmez; bu mühürleri yapanlar iz bırakmaz.",
              "I have seen this mark only once: on a very old scroll in our archive. A forbidden kind of seal. It locks a person's memories. No one knows who made it; those who make such seals leave no trace."),
        light=("Tuhaf olan şu: birkaç gecedir köyün doğusundaki eski mezarlıkta soluk mavi bir ışık yanıyor. Bekçi yaklaşınca sönüyor, uzaklaşınca yeniden yanıyor. Sen bu topraklara geldiğin gece başladı.",
               "Here is what is strange: for some nights a pale blue light has burned in the old graveyard east of the village. When the keeper comes near it goes out; when he walks away it burns again. It began the night you came to these lands."),
        whisper=("Mezarlık. Ne romantik. Kimin mezarı acaba?", "A graveyard. How romantic. Whose grave, I wonder?")),
    "sand": dict(
        arrive=("Kum fırtınasının içinden Kum Köyü'nün kapısına varıyorsun. Muhafızlar silahlarını çekiyor; kolundaki mührü görünce birbirlerine bakıyor ve haber salıyorlar. Kazekage kumların içinden yanına geliyor.",
                "Out of the sandstorm you reach the Sand's gate. The guards draw steel; seeing the seal on your arm they look at each other and send word. The Kazekage comes to you out of the sand."),
        seal=("Kolundaki işaret bir hafıza mührü. Büyükannem böyle mühürlerden söz ederdi: insan kendi geçmişini kilitler ve anahtarını saklar. Kim yaptıysa adını hiçbir yere yazmamış.",
              "The mark on your arm is a memory seal. My grandmother spoke of such seals: a person locks their own past and hides the key. Whoever made this wrote their name nowhere."),
        light=("Birkaç gecedir köyün kuzeyindeki yanmış kukla atölyesinin kalıntılarında mavi bir ışık görünüyor. Kum fırtınası bile söndüremiyor. Sen geldiğinden beri.",
               "For some nights a blue light has shown in the ruins of the burnt puppet workshop north of the village. Not even the sandstorm puts it out. Ever since you came."),
        whisper=("Yanmış bir atölye. Kokusunu hatırlıyor gibiyim.", "A burnt workshop. I think I remember the smell.")),
    "mist": dict(
        arrive=("Sisin içinden bir muhafız beliriyor. Kolunu görünce bir adım geri atıyor ve sise doğru bir şey fısıldıyor. Sisin içinden Mizukage beliriyor.",
                "A guard appears out of the mist. Seeing your arm he steps back and whispers something into the mist. Out of the mist the Mizukage appears."),
        seal=("Bu bir hafıza mührü. Kanlı Sis günlerinde bazı ninjalar sırlarını böyle saklardı. Ama bu mühür onlardan daha eski ve daha ustaca. Kimin elinden çıktığını bilen kalmadı.",
              "This is a memory seal. In the days of the Bloody Mist some shinobi hid their secrets this way. But this seal is older and finer than theirs. No one is left who knows whose hand made it."),
        light=("Birkaç gecedir köyün batısındaki eski iskelede, sisin içinde mavi bir ışık titriyor. Balıkçılar oraya yaklaşmıyor. Sen bu sulara geldiğin gece başladı.",
               "For some nights a blue light has flickered in the mist on the old pier west of the village. The fishermen won't go near. It began the night you came to these waters."),
        whisper=("Eski bir iskele. Orada biri hâlâ bekliyor. Gidip bakmalısın.", "An old pier. Someone is still waiting there. You should go and see.")),
    "cloud": dict(
        arrive=("Bulut Köyü'nün kayalık merdivenlerinde bir muhafız önünü kesiyor. Koluna bakıp yutkunuyor. Bir şimşek çakıyor ve Raikage tam karşında duruyor.",
                "On the Cloud's rocky stairs a guard bars your way. He looks at your arm and swallows. Lightning flashes, and the Raikage stands right before you."),
        seal=("Laf kalabalığı sevmem: kolundaki şey bir hafıza mührü. Yasak. Kim yaptıysa çok iyi ninjaymış ve kimseye görünmemiş.",
              "I don't like long talk: the thing on your arm is a memory seal. Forbidden. Whoever made it was a very good shinobi and let no one see them."),
        light=("Birkaç gecedir köyün güneyindeki rüzgar kayasının dibinde mavi bir ışık yanıyor. Eski hapishanenin duvarına bakan yerde. Sen geldiğin gece başladı. Tesadüf sevmem.",
               "For some nights a blue light has burned at the foot of the wind rock south of the village. Where it faces the old prison wall. It began the night you came. I don't like coincidences."),
        whisper=("Hapishane. Bu dünyada ne çok kapı kapanmış, değil mi?", "A prison. So many doors have been shut in this world, haven't they?")),
    "stone": dict(
        arrive=("Taş Köyü'nün girişinde, yıkık bir köprünün yanında bir muhafız seni durduruyor. Kolunu görünce telsize bir şey söylüyor. Az sonra Tsuchikage havada süzülerek yanına iniyor.",
                "At the entrance to the Stone, beside a broken bridge, a guard stops you. Seeing your arm he says something into his radio. Soon the Tsuchikage floats down beside you."),
        seal=("Hafıza mührü. Toprağın katmanları gibi: üstte bugün, altta gömülü olan dün. Biri dününü kendi elleriyle gömmüş. Kim olduğunu toprak bile söylemiyor.",
              "A memory seal. Like the layers of the earth: today on top, yesterday buried beneath. Someone buried their yesterday with their own hands. Not even the earth says who."),
        light=("Birkaç gecedir köyün doğusundaki yıkık köprünün başında mavi bir ışık yanıyor. Köprü ustası Genta her sabah oraya gidip ışığa bakıyor. Sen geldiğinden beri.",
               "For some nights a blue light has burned at the head of the broken bridge east of the village. Genta the bridge-builder goes there every morning to look at it. Ever since you came."),
        whisper=("Köprüler yıkılır. Bazen insanın iyileşmeden önce neyin yıkıldığını görmesi gerekir. Yanında olacağım.", "Bridges fall. Sometimes one must see what fell before one can heal. I'll be with you.")),
}
ASK = ("Kim olduğunu bilmiyorum ve açıkçası sana güvenmiyorum. Ama o ışıkla bir bağın varsa, onu en iyi sen çözersin. Git ve bak. Yeri haritana işaretliyorum.",
       "I don't know who you are and, frankly, I don't trust you. But if you have some bond with that light, you are the one to untangle it. Go and look. I'm marking the place on your map.")
for key, k in KAGES.items():
    scene("kage_" + key, [
        L("narrator", *k["arrive"]),
        L("kage_" + key, *k["seal"]),
        L("kage_" + key, *k["light"]),
        L("kage_" + key, *ASK),
        L("whisper", *k["whisper"]),
        L("kage_" + key, "Bir şey daha: bu köyde mi kalacaksın, yoksa yoluna mı devam edeceksin?",
          "One more thing: will you stay in this village, or go on your way?"),
    ], choices=[
        C("join", "Bu köye katılmak istiyorum.", "I want to join this village.", do=["join_village", "met_kage"], cond="no_village"),
        C("wander", "Yoluma devam edeceğim.", "I'll go on my way.", do=["flag:wanderer", "met_kage"], cond="no_village"),
        C("member", "Ben zaten bir köye bağlıyım. Sadece cevap arıyorum.", "I already belong to a village. I'm only looking for answers.",
          do=["met_kage"], cond="has_village"),
    ], music="explore")

scene("ch1_dream", [
    L("narrator", "O gece köyün kenarında, Hana'nın yaktığı ateşin başında uyuyakalıyorsun.",
      "That night you fall asleep by the fire Hana built at the edge of the village."),
    L("narrator", "Rüyanda bir köy yanıyor. Bir çocuk ağlıyor. Biri, senin sesinle, \"Sözünü tut\" diyor.",
      "In your dream a village burns. A child is crying. Someone says, in your voice: \"Keep your word.\""),
    L("narrator", "Suya eğiliyorsun. Sudaki yüz bir an başka birinin yüzü oluyor, sonra yine bu yabancı yüz.",
      "You bend over water. For a moment the face in it is someone else's, then this stranger's face again."),
    L("whisper", "Hatırlamaya başladın. Bunu sevmeyeceksin.", "You've started to remember. You won't like it."),
], mode="memory", music="memory", next="ch1_end")

scene("ch1_end", [
    L("hana", "Uyan! Sayıklıyordun. Şu parşömen... cebinden düştü. Üstünde kanla yazılmış bir mühür var.",
      "Wake up! You were talking in your sleep. This scroll... it fell out of your pocket. There's a seal on it, written in blood."),
    L("narrator", "(Shinobi Köken Parşömeni'ni okuyunca kanının sırrı, yani klanın ortaya çıkar.)",
      "(Read the Shinobi Origin Scroll and the secret of your blood, your clan, comes out.)"),
    L("hana", "Bir şey daha var. Yolda tüccarlar konuşuyordu: Kum'da, Sis'te, Bulut'ta, Taş'ta da geceleri mavi ışıklar görülmüş. Hepsi sen uyandığın gece başlamış.",
      "There's something else. Merchants on the road were talking: blue lights have been seen at night by the Sand, the Mist, the Cloud and the Stone too. All of them began the night you woke."),
    L("hana", "Köyleri haritama işaretledim. Işıkların tam yerini her köyün Kage'si bilir; ama sana söylerler mi, orası belli değil.",
      "I've marked the villages on my map. Each village's Kage knows exactly where its light is; whether they'll tell you is another matter."),
    L("whisper", "Işıklar bizi çağırıyor. Ya da biz onları. Git ve topla. Hepsini.", "The lights are calling us. Or we them. Go and gather them. All of them."),
    L("narrator", "BÖLÜM 1 SONU.", "END OF CHAPTER 1."),
    L("narrator", "BÖLÜM 2: MAVİ IŞIKLAR. Haritadaki köylere yürü, Kage'lerden ışıkların yerini öğren.",
      "CHAPTER 2: THE BLUE LIGHTS. Walk to the villages on your map and learn from their Kage where the lights are."),
], music="", after=["give_origin", "stage:ch2", "objective:fragment"])

# ------------------------------------------------------------------ chapter 2: the memory fragments
# Each piece is a memory scene (red edges): the player lives a moment from the war years and chooses how they
# remember it. The choice is light or shadow; the Whisper always knows a little more than it says.

FRAGMENTS = {
    "leaf": dict(
        lines=[("narrator", "Taşa dokunduğun anda dünya kararıyor. Yağmur. Ellerinde bir kunai, önünde bir mezar taşı.",
                "The moment you touch the stone the world goes dark. Rain. A kunai in your hands, a gravestone before you."),
               ("narrator", "Taşa bir isim kazıyorsun. Harfler senin elinden çıkıyor ama okuyamıyorsun; yağmur hepsini siliyor.",
                "You are carving a name into the stone. The letters come from your hand but you cannot read them; the rain washes them away."),
               ("you", "Özür dilerim. Bunu senin için yapıyorum.", "I'm sorry. I'm doing this for you."),
               ("narrator", "Arkandan bir ses: \"Bunu yapma. Bir kez kazırsan geri dönüşü yok.\"", "A voice behind you: \"Don't. Once you carve it there's no going back.\"")],
        light=("Kunaiyi bırak", "Drop the kunai"), shadow=("Kazımaya devam et", "Keep carving"),
        whisper=("O isim... Bir gün onu da hatırlayacaksın. Ve keşke hatırlamasaydım diyeceksin.",
                 "That name... One day you'll remember it too. And you'll wish you hadn't."),
        note=("Taşın altına gömdüğüm şeyi kimse bulmasın. Ben bile. Eğer bunu okuyorsan, mühür tutmuş demektir.",
              "Let no one find what I buried under the stone. Not even me. If you are reading this, the seal held.")),
    "sand": dict(
        lines=[("narrator", "Kum gözlerini dolduruyor. Açtığında gece; bir kukla atölyesi alevler içinde.",
                "Sand fills your eyes. When they open it is night; a puppet workshop is in flames."),
               ("narrator", "Masanın altında küçük bir çocuk saklanıyor. Gözleri sana bakıyor. Elinde yarım kalmış bir kukla.",
                "A small child hides under the table. Its eyes are on you. In its hands, a half-finished puppet."),
               ("you", "Kimse burada olmamalıydı. Boş olacaktı.", "No one was supposed to be here. It was meant to be empty."),
               ("narrator", "Tavan kirişi çatırdıyor. Bir nefeslik zamanın var.", "A roof beam creaks. You have one breath of time.")],
        light=("Çocuğu dışarı taşı", "Carry the child out"), shadow=("Arkanı dön ve git", "Turn and walk away"),
        whisper=("O çocuk büyüdü. Kum Köyü'nde kuklalar yapıyor. Seni hâlâ rüyasında görüyor.",
                 "That child grew up. It makes puppets in the Sand. It still sees you in its dreams."),
        note=("Atölyenin boş olduğuna kendimi inandırdım. İşime gelen buydu.",
              "I made myself believe the workshop was empty. It suited me.")),
    "mist": dict(
        lines=[("narrator", "Sis seni yutuyor. Eski iskeledesin; karşında genç bir ninja, elinde mühürlü bir parşömen.",
                "The mist swallows you. You are on the old pier; before you a young shinobi, a sealed scroll in his hand."),
               ("narrator", "\"Bunu Kage'ye götürürsem savaş biter,\" diyor Ryūsei. \"Gel benimle. Birlikte götürelim.\"",
                "\"If I take this to the Kage the war ends,\" says Ryūsei. \"Come with me. We'll take it together.\""),
               ("you", "Parşömende ne yazıyor, Ryūsei?", "What does the scroll say, Ryūsei?"),
               ("narrator", "Gülümsüyor. \"Senin adın.\"", "He smiles. \"Your name.\"")],
        light=("Ona güven", "Trust him"), shadow=("Parşömeni ondan al", "Take the scroll from him"),
        whisper=("Ryūsei o gece iskeleden dönmedi. Parşömen de dönmedi. Ama sen döndün.",
                 "Ryūsei didn't come back from the pier that night. Neither did the scroll. But you did."),
        note=("R. haklıydı. Adım o parşömende yazılı kalsaydı her şey biterdi. Bitmesine izin veremezdim.",
              "R. was right. Had my name stayed on that scroll it would all have ended. I couldn't let it end.")),
    "cloud": dict(
        lines=[("narrator", "Rüzgar kulaklarında uğulduyor. Taş bir koridor; elinde ağır bir anahtar.",
                "Wind howls in your ears. A stone corridor; a heavy key in your hand."),
               ("narrator", "Hücrenin içindeki yaşlı adam parmaklıklara yaslanmış, sana bakıyor. Gözleri sakin.",
                "The old man in the cell leans on the bars, watching you. His eyes are calm."),
               ("narrator", "\"Kilitle istersen,\" diyor. \"Sen dönünce ben burada olacağım. Hep olacağım.\"",
                "\"Lock it if you like,\" he says. \"When you come back I'll be here. I always will.\""),
               ("you", "Neden kaçmıyorsun? Kapı açık.", "Why don't you run? The door is open.")],
        light=("Anahtarı bırak", "Leave the key"), shadow=("Kapıyı kilitle", "Lock the door"),
        whisper=("O adam yıllardır duvara bir yüz çiziyor. Sorgu odasının kapısındaki katibin yüzünü. Bir türlü benzetemiyor.",
                 "For years that man has drawn a face on his wall. The face of the clerk at the interrogation room door. He can never get it right."),
        note=("Yaşlı adam her şeyi biliyor. Onu susturmanın tek yolu onu beklemeye bırakmaktı.",
              "The old man knows everything. The only way to silence him was to leave him waiting.")),
    "stone": dict(
        lines=[("narrator", "Ayaklarının altında toprak titriyor. Bir köprünün ortasındasın; köprünün ayaklarına patlayıcı mühürler sarılmış.",
                "The ground trembles under your feet. You are in the middle of a bridge; explosive tags wrapped round its piers."),
               ("narrator", "Uzakta, köprünün başında genç bir usta bağırıyor: \"Daha bitmedi! Üstünde insanlar var!\"",
                "Far off, at the head of the bridge, a young builder shouts: \"It's not finished! There are people on it!\""),
               ("you", "Eğer bu köprü durursa, ordular geçer.", "If this bridge stands, the armies cross."),
               ("narrator", "Parmaklarının ucunda bir el mührü bekliyor.", "A hand seal waits at your fingertips.")],
        light=("Köprüden in", "Step off the bridge"), shadow=("Mühürleri ateşle", "Fire the tags"),
        whisper=("Genta o gün köprünün başındaydı. Hâlâ her sabah oraya gidiyor. Kimi beklediğini biliyor musun?",
                 "Genta was at the head of the bridge that day. He still goes there every morning. Do you know who he waits for?"),
        note=("Köprü yıkıldı ve savaş bir gün daha uzadı. Sonra bir ay. Sonra bir yıl. Beş yıl olana kadar.",
              "The bridge fell and the war went on one more day. Then a month. Then a year. Until it was five years.")),
}
LIGHT = ("Soluk mavi ışık eski bir taş sütunun tepesinde titriyor. Yaklaştıkça kolundaki mühür onunla aynı ritimde atmaya başlıyor. Elini uzatıyorsun.",
         "The pale blue light flickers on top of an old stone pillar. As you come near, the seal on your arm begins to beat in time with it. You reach out.")
for key, f in FRAGMENTS.items():
    scene("frag_" + key, [L("narrator", *LIGHT)] + [L(who, t, e) for who, t, e in f["lines"]], choices=[
        C("light", *f["light"], next="frag_end_" + key, do=["light:1", "fragment"], remember=True),
        C("shadow", *f["shadow"], next="frag_end_" + key, do=["shadow:1", "fragment"], remember=True),
    ], mode="memory", music="memory", timer=15, default="shadow")
    scene("frag_end_" + key, [
        L("whisper", *f["whisper"]),
        L("narrator", "Avucunda buruşmuş bir kâğıt var. Üstündeki el yazısı... senin el yazın.",
          "There is a crumpled paper in your palm. The handwriting on it... is yours."),
    ], music="memory", after=["note:" + key, "check_crack"])
    NOTES_TR["note." + key], NOTES_EN["note." + key] = f["note"]

# ------------------------------------------------------------------ the armband's journal

OBJECTIVES = {
    "talk_hana": ("Mağaradaki yabancıyla konuş.", "Talk to the stranger in the cave."),
    "leave_cave": ("Mağaradan çık.", "Leave the cave."),
    "defeat_raijin": ("Saldırganı durdur.", "Stop the attacker."),
    "crossroads": ("Beş yolun ayrıldığı kavşağa git (%s blok, %s).", "Go to the crossroads of the five roads (%s blocks, %s)."),
    "travel": ("Seçtiğin köye git (%s blok, %s).", "Go to the village you chose (%s blocks, %s)."),
    "fragment": ("Haritadaki işaretlere yürü: köylerin Kage'leri ve mavi ışıklar (%s/3 anı).",
                 "Walk to the marks on your map: the villages' Kage and the blue lights (%s/3 memories)."),
    "crack": ("Mühür çatladı. Hikaye devam edecek.", "The seal has cracked. To be continued."),
    "next": ("En yakın işaret: %s blok, %s.", "Nearest mark: %s blocks, %s."),
    "none": ("Bölüm 1 bitti. Hikaye devam edecek.", "Chapter 1 is over. To be continued."),
    "elsewhere": ("Hikaye Shinobi Dünyası'nda sürüyor. Oraya dön (Shinobi Dünyası tuşu); görevin seni orada bekliyor.", "The story goes on in the Shinobi World. Go back there (the Shinobi World key); your task waits for you."),
}
EXTRA = {
    "who.narrator": ("", ""), "who.whisper": ("Fısıltı", "The Whisper"), "who.hana": ("Hana Kurogane", "Hana Kurogane"),
    "who.raijin": ("Sessiz Ninja", "The Silent Shinobi"), "who.you": ("Sen", "You"),
    "who.guard_leaf": ("Yaprak Muhafızı", "Leaf Guard"), "who.guard_sand": ("Kum Muhafızı", "Sand Guard"),
    "who.guard_mist": ("Sis Muhafızı", "Mist Guard"), "who.guard_cloud": ("Bulut Muhafızı", "Cloud Guard"),
    "who.guard_stone": ("Taş Muhafızı", "Stone Guard"),
    "who.kage_leaf": ("Hokage", "Hokage"), "who.kage_sand": ("Kazekage", "Kazekage"), "who.kage_mist": ("Mizukage", "Mizukage"),
    "who.kage_cloud": ("Raikage", "Raikage"), "who.kage_stone": ("Tsuchikage", "Tsuchikage"),
    "map.title": ("Hana'nın Haritası", "Hana's Map"),
    "map.you": ("Sen", "You"), "map.cave": ("Sessiz Mağara", "The Silent Cave"), "map.cross": ("Beş Yol Kavşağı", "Crossroads of Five Roads"),
    "map.village": ("Gideceğin köy", "The village you chose"), "map.kage": ("Mavi ışık söylentisi: köyün Kage'siyle konuş", "Rumour of a blue light: speak with the village's Kage"),
    "map.frag": ("Mavi ışık", "A blue light"), "map.done": ("Sönen ışık (anı bulundu)", "A light gone out (memory found)"),
    "map.hint": ("Fare tekerleği: yakınlaştır. Sürükle: kaydır.", "Mouse wheel: zoom. Drag: pan."),
    "map.tooltip": ("Hikayenin seni beklediği yerler işaretli. Sağ tıkla.", "The places the story waits for you are marked. Right-click."),
    "note.title": ("Buruşmuş Not", "Crumpled Note"), "note.author": ("?", "?"),
    "lost_name": ("Kayıp", "Lost"),
    "journal.title": ("Hikaye", "Story"),
    "remember": ("Bu seçim hatırlanacak.", "This choice will be remembered."),
    "continue": ("Devam", "Continue"),
    "seal.0": ("Mühür: soğuk", "Seal: cold"), "seal.1": ("Mühür: ılık", "Seal: lukewarm"),
    "seal.2": ("Mühür: sıcak", "Seal: warm"), "seal.3": ("Mühür: yakıcı!", "Seal: burning!"),
    "dir.0": ("güney", "south"), "dir.1": ("güneybatı", "south-west"), "dir.2": ("batı", "west"), "dir.3": ("kuzeybatı", "north-west"),
    "dir.4": ("kuzey", "north"), "dir.5": ("kuzeydoğu", "north-east"), "dir.6": ("doğu", "east"), "dir.7": ("güneydoğu", "south-east"),
    "armband_received": ("Elinde bir Mühürlü Kol Bandı var. Sağ tıkla.", "You hold a Sealed Armband. Right-click it."),
    "free_chosen": ("Serbest oyun. Fikrin değişirse kol bandına yine sağ tıkla.", "Free play. If you change your mind, right-click the armband again."),
    "not_shinobi_world": ("Shinobi dünyası kapalı; hikaye başlatılamadı.", "The shinobi world is unavailable; the story could not start."),
    "spawns_paused": ("Hikaye başladı: düşman ninjalar şimdilik bu dünyada doğmuyor.", "The story began: hostile shinobi do not spawn in this world for now."),
    "tooltip": ("Kırmızı bir mühür. Sağ tıkla: hikaye.", "A red seal. Right-click: the story."),
    # the story panel (U), HIKAYE_BOLUM5_6_PLAN.md 6
    "panel.title": ("Unutulan Shinobi", "The Forgotten Shinobi"),
    "journal.title": ("GÖREVLER", "QUESTS"),
    "journal.close": ("ESC: kapat · ↑↓ seç", "ESC: close · ↑↓ select"),
    "journal.empty": ("Henüz görev yok. Mühürlü kolluğa sağ tıklayarak hikayeyi başlat.", "No quests yet. Right-click the Sealed Armband to begin the story."),
    "journal.group.main": ("Ana Hikâye", "Main Story"),
    "journal.group.heart": ("Gönül İşleri", "Matters of the Heart"),
    "journal.group.done": ("Tamamlananlar", "Completed"),
    "journal.where_main": ("Shinobi Dünyası", "The Shinobi World"),
    "journal.goals": ("Hedefler", "Objectives"),
    "journal.finished": ("Tamamlandı.", "Done."),
    "journal.heart": ("Gönül: %s", "Affection: %s"),
    "journal.bond.story": ("%1$s ile yolun kesişti. Ne kadar yakınlaşacağınız sözlerine, hediyelerine ve yaptıklarına bağlı.",
                           "Your road crossed that of %1$s. How close you grow depends on your words, your gifts and your deeds."),
    "journal.bond.ask": ("%1$s ile konuş: senden isteyeceği bir şey var.", "Talk to %1$s: she has something to ask of you."),
    "journal.bond.know": ("%1$s ile sohbet et ya da ona hediye ver (günde bir). 8 çiçekli buket en güzelidir.",
                          "Chat with %1$s or give her a gift (one a day). The eight-flower bouquet is the finest."),
    "journal.bond.confess": ("Kalbini %1$s ile paylaşabilirsin (+30 puan geçildi).", "You may open your heart to %1$s (past +30)."),
    "journal.bond.propose": ("+90'ı geçtiniz: %1$s ile konuşup evlenme teklif edebilirsin.", "Past +90: talk to %1$s and you may propose."),
    "journal.bond.married": ("Evlisiniz. %1$s seninle yola çıkabilir ya da evde bekleyebilir.", "You are married. %1$s can travel with you or wait at home."),
    "journal.bond.cold": ("Aranız soğuk. %1$s ile konuşarak ve hediyelerle gönlünü almayı dene.", "Things are cold. Try to win %1$s back with talk and gifts."),
    "journal.parted.-1": ("%1$s yollarınızı ayırdı.", "%1$s parted ways with you."),
    "journal.parted.-2": ("%1$s artık yok.", "%1$s is gone."),
    "goal.busy": ("Önce açık işini bitir: tanık seni bekliyor, ama bir köyün işi hâlâ yarım.", "Finish your open task first: this witness can wait, another village's errand is still half done."),
    "goal.away": ("Görevin yerinden uzaklaştın. Zaman, dönene kadar işlemiyor.", "You've left the task's place. Time stands still until you're back."),
    "truce": ("Önce sahneyi oku (kol bandı). Konuşma bitene kadar kimse vurmuyor.", "Read the scene first (armband). Nobody strikes until the talk is over."),
    "reward.chapter": ("Bölüm %s tamamlandı: +%s skill puanı, +%s jutsu puanı.", "Chapter %s complete: +%s skill points, +%s jutsu points."),
    "reward.memory": ("Hafızan yerine geldi; eski gücün de geri döndü: +%s Ninjutsu, +%s Medical, +%s Taijutsu.",
                      "Your memory is whole, and your old strength returns: +%s Ninjutsu, +%s Medical, +%s Taijutsu."),
    "panel.tab.main": ("Ana Hikaye", "Main Story"), "panel.tab.side": ("Yan Hikayeler", "Side Stories"),
    "panel.tab.red": ("Teşkilat", "The Organisation"), "panel.tab.white": ("Ak Yol", "The White Road"),
    "panel.chapters": ("Bölümler", "Chapters"), "panel.chapter": ("Bölüm %s: %s", "Chapter %s: %s"),
    "panel.ch.0": ("Uyanış", "Awakening"), "panel.ch.1": ("Beş Yol", "Five Roads"), "panel.ch.2": ("Mavi Işıklar", "Blue Lights"),
    "panel.ch.3": ("Gönderilemeyen Mektup", "The Unsent Letter"), "panel.ch.4": ("Çatlak", "The Crack"),
    "panel.ch.5": ("Kırılma", "Breaking"), "panel.ch.6": ("???", "???"),
    "panel.ch.6.red": ("Kızıl Yol", "The Red Road"), "panel.ch.6.white": ("Ak Yol", "The White Road"),
    "panel.now": ("Şimdi", "Now"),
    "panel.track_on": ("Takip: açık", "Follow: on"), "panel.track_off": ("Takip: kapalı", "Follow: off"),
    "panel.track_hint": ("Açıkken mühür hedefe yaklaştıkça ısınır (ekranın altındaki yazı ve uğultu).",
                         "While on, the seal warms as you near the goal (the line over the hotbar and the hum)."),
    "panel.map": ("Harita", "Map"),
    "panel.pending": ("Bekleyen sahneye dön", "Back to the waiting scene"),
    "panel.not_started": ("Hikaye başlamadı. Mühürlü Kol Bandı'na sağ tıkla.", "The story has not begun. Right-click the Sealed Armband."),
    "panel.side_none": ("Henüz yan hikaye yok. Yolda karşına çıkacaklar.", "No side stories yet. They will find you on the road."),
    "panel.path_soon": ("Bu sayfa seçtiğin yolla dolacak.", "This page will fill with the road you chose."),
    # the inner voice: one line atop the page, by chapter (the player's own thought, never the Whisper's)
    "panel.voice.0": ("Kimim ben? Bu mağara neden bu kadar tanıdık?", "Who am I? Why does this cave feel so familiar?"),
    "panel.voice.0_done": ("Ellerim savaşmayı biliyor. Ben bilmiyorum.", "My hands know how to fight. I do not."),
    "panel.voice.1": ("Beş yol. Hangisi beni bana götürür?", "Five roads. Which one leads me back to myself?"),
    "panel.voice.1_done": ("Yabancılar bana iyi davranıyor. Neden içim rahat değil?", "Strangers are kind to me. Why can I not rest?"),
    "panel.voice.2": ("Her ışık bir parça. Parçalar birleşince ne göreceğim?", "Every light is a piece. What will I see when they come together?"),
    "panel.voice.2_done": ("O el yazısı benim. Bunu hatırlamak istemiyorum.", "That handwriting is mine. I do not want to remember this."),
    "panel.voice.3": ("Bir kadın kocasını bekliyor. Neden bu kadar acıtıyor?", "A woman waits for her husband. Why does it hurt this much?"),
    "panel.voice.3_done": ("Mühür kanıyor. Bir şey dışarı çıkmak istiyor.", "The seal is bleeding. Something wants out."),
    "panel.voice.4": ("Aynada kim var? Görmeye hazır mıyım?", "Who is in the mirror? Am I ready to see?"),
    "panel.voice.4_done": ("Hepsini ben yaptım. Hepsini.", "I did all of it. All of it."),
    "panel.voice.5": ("Ses susmuyor.", "The voice will not stop."),
    "panel.voice.5_done": ("Hâlâ buradayım. Şimdi ne olacak?", "I am still here. What now?"),
    "panel.voice.6": ("Bu yolun sonunu ben seçtim.", "I chose where this road ends."),
    "panel.voice.6_done": ("Bitti.", "It is over."),
}


sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import story_chapters  # noqa: E402  chapters 2-4 (HIKAYE_TAM_METIN.md)
import story_ch5  # noqa: E402  chapter 5, the common opening (HIKAYE_BOLUM5_6_PLAN.md 3)
import story_recruits  # noqa: E402  chapter 5A, the Red Road's recruits (HIKAYE_BOLUM5_6_PLAN.md 4)
import story_ch6_red  # noqa: E402  chapter 6A, the Great War and the villages (HIKAYE_BOLUM5_6_PLAN.md 4)
import story_union  # noqa: E402  chapters 5B-6B, the White Road (HIKAYE_BOLUM5_6_PLAN.md 5)
import story_council  # noqa: E402  the Union's council requests, after the White Road
import story_romance  # noqa: E402  romance (StoryRomance.java)
import story_side  # noqa: E402  village errands and the pupil (StorySide.java)

story_chapters.add(scene, L, C, OBJECTIVES, EXTRA)
story_ch5.add(scene, L, C, OBJECTIVES, EXTRA)
story_recruits.add(scene, L, C, OBJECTIVES, EXTRA)
story_ch6_red.add(scene, L, C, OBJECTIVES, EXTRA)
story_union.add(scene, L, C, OBJECTIVES, EXTRA)
story_council.add(scene, L, C, OBJECTIVES, EXTRA)
story_romance.add(scene, L, C, OBJECTIVES, EXTRA)
story_side.add(scene, L, C, OBJECTIVES, EXTRA)


def main(root):
    T = "text.naruto_shinobi_nations.story."
    tr, en, out = {}, {}, {}
    for sid, sc in S.items():
        lines = []
        for i, line in enumerate(sc["lines"]):
            key = f"{sid}.{i + 1}"
            tr[T + key], en[T + key] = line["tr"].replace("%name%", "%1$s"), line["en"].replace("%name%", "%1$s")
            lines.append(dict(who=line["who"], key="story." + key, cut=line["cut"]))
        choices = []
        for c in sc["choices"]:
            key = f"{sid}.c.{c['id']}"
            tr[T + key], en[T + key] = c["tr"].replace("%name%", "%1$s"), c["en"].replace("%name%", "%1$s")
            choices.append(dict(id=c["id"], key="story." + key, next=c["next"], do=c["do"], remember=c["remember"], cond=c["cond"]))
        out[sid] = dict(lines=lines, choices=choices, next=sc["next"], do=sc["do"], after=sc["after"], mode=sc["mode"],
                        music=sc["music"], timer=sc["timer"], default=sc["default"])
    for key, (t, e) in OBJECTIVES.items():
        tr[T + "objective." + key], en[T + "objective." + key] = t, e
    for key, (t, e) in EXTRA.items():
        tr[T + key], en[T + key] = t, e
    tr["item.naruto_shinobi_nations_story.sealed_armband"], en["item.naruto_shinobi_nations_story.sealed_armband"] = "Mühürlü Kol Bandı", "Sealed Armband"
    tr["item.naruto_shinobi_nations_story.story_map"], en["item.naruto_shinobi_nations_story.story_map"] = "Hana'nın Haritası", "Hana's Map"
    tr["item.naruto_shinobi_nations_story.flower_bouquet"], en["item.naruto_shinobi_nations_story.flower_bouquet"] = "Çiçek Buketi", "Flower Bouquet"
    tr["key.naruto_shinobi_nations_story.panel"], en["key.naruto_shinobi_nations_story.panel"] = "Hikaye paneli", "Story panel"
    tr["key.naruto_shinobi_nations_story.journal"], en["key.naruto_shinobi_nations_story.journal"] = "Görev günlüğü", "Quest journal"
    tr["key.categories.naruto_shinobi_nations_story"], en["key.categories.naruto_shinobi_nations_story"] = "Unutulan Shinobi", "The Forgotten Shinobi"
    for key in NOTES_TR:
        tr[T + key], en[T + key] = NOTES_TR[key], NOTES_EN[key]
    for name in out:   # every next scene exists, and every scene an action plays or a goal leads to
        for nxt in [out[name]["next"]] + [c["next"] for c in out[name]["choices"]]:
            assert not nxt or nxt in out, (name, nxt)
        actions = out[name]["do"] + out[name]["after"] + [a for c in out[name]["choices"] for a in c["do"]]
        for act in actions:
            kind, _, arg = act.partition(":")
            parts = arg.split("|")
            refs = {"play": parts[:1], "branch": parts[1:3]}.get(kind, [])
            if kind == "goal":
                where = {"reach": [3], "night": [1], "nextnight": [1], "clear": [2], "collect": [2], "escort": [4], "sneak": [4, 5],
                         "touch": [2], "touchall": [3], "wait": [2], "meet": []}[parts[0]]
                refs = [parts[i] for i in where]
            if kind == "wave" and len(parts) > 4 and parts[4].startswith("floor:"):
                refs = [parts[4][6:]]
            if kind == "wave" and len(parts) > 6:
                refs = [parts[6]]
            for ref in refs:
                assert ref in out, (name, act, ref)
    path = os.path.join(root, "story-addon/src/main/resources/data/naruto_shinobi_nations_story/story/scenes.json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
    lang = os.path.join(root, "story-addon/src/main/resources/assets/naruto_shinobi_nations_story/lang/")
    for name, table in (("tr_tr.json", tr), ("en_us.json", en)):
        p = lang + name
        raw = open(p, "rb").read()
        bom = raw.startswith(b"\xef\xbb\xbf")
        data = json.loads(raw.decode("utf-8-sig"))
        data = {k: v for k, v in data.items() if not k.startswith(T) and k not in ("item.naruto_shinobi_nations_story.sealed_armband", "item.naruto_shinobi_nations_story.story_map", "item.naruto_shinobi_nations_story.flower_bouquet")}
        data.update(table)
        text = json.dumps(data, ensure_ascii=False, indent=2) + "\n"
        open(p, "wb").write((b"\xef\xbb\xbf" if bom else b"") + text.encode("utf-8"))
    print("story:", len(out), "scenes,", len(tr), "lang keys")


if __name__ == "__main__":
    main(sys.argv[1])
