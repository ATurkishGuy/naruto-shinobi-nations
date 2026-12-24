package org.narutoshinobinations.mod;

/** Runs without Minecraft bootstrap; exercises actual server-shared combat rules. */
public final class AvatarRulesRegressionTest {
    public static void main(String[] args) throws Exception {
        Class<?> rules;
        try { rules=Class.forName("org.narutoshinobinations.mod.AvatarCombatRules"); }
        catch(ClassNotFoundException e) { throw new AssertionError("Server avatar combat rules are not implemented",e); }
        int[][] expected={{0,0,0},{1,1,0},{2,1,0},{3,1,0},{4,1,0},{5,1,1},{6,1,1},{7,0,0}};
        for(var row:expected) {
            eq(rules.getMethod("canPunch",int.class).invoke(null,row[0]),row[1]==1,"punch stage "+row[0]);
            eq(rules.getMethod("canDive",int.class).invoke(null,row[0]),row[2]==1,"dive stage "+row[0]);
        }
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,11f,2,false),22f,"stage 2 doubles the normal hit");
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,11f,6,false),44f,"stage 6 is 4x");
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,11f,0,true),33f,"wood human is 3x");
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,10f,3,false),25f,"stage 3 is 2.5x");
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,10f,5,false),35f,"stage 5 is 3.5x");
        eq(rules.getMethod("punchDamage",float.class,int.class,boolean.class).invoke(null,10f,1,false),15f,"stage 1 is 1.5x");
        var steps=rules.getMethod("diveSteps",double.class);
        eq(steps.invoke(null,9.9),0,"under 10 blocks adds nothing");
        eq(steps.invoke(null,57.0),5,"one step per 10 blocks");
        eq(steps.invoke(null,200.0),20,"200 blocks is the cap");
        eq(steps.invoke(null,900.0),20,"higher than 200 adds nothing");
        eq(rules.getMethod("diveDamageScale",int.class).invoke(null,20),3f,"max dive damage x3");
        eq(rules.getMethod("diveBlockRadius",int.class).invoke(null,20),48,"max crater radius, 4x the old 12");
        eq(rules.getMethod("diveBlockRadius",int.class).invoke(null,0),20,"ground-level dive crater, 4x the old 5");
        eq(rules.getMethod("validInput",float.class,float.class,float.class,float.class).invoke(null,0f,0f,Float.NaN,0f),false,"NaN rejected");
        eq(rules.getMethod("validInput",float.class,float.class,float.class,float.class).invoke(null,0f,0f,0f,Float.POSITIVE_INFINITY),false,"infinity rejected");
        // The old outer cap (172) is unreachable: min(116,inner)+48 is at most 164.
        Class<?> action=Class.forName("org.narutoshinobinations.mod.AvatarAction");
        Object state=action.getConstructor().newInstance();
        var start=action.getMethod("startPunch",long.class); var tick=action.getMethod("advance",long.class);
        start.invoke(state,100L);
        eq(tick.invoke(state,105L),false,"no hit before contact frame");
        eq(tick.invoke(state,106L),true,"one contact at tick six");
        eq(tick.invoke(state,106L),false,"same tick cannot hit twice");
        eq(tick.invoke(state,107L),false,"next tick cannot repeat contact");
        tick.invoke(state,112L); start.invoke(state,112L);
        eq(action.getMethod("kind").invoke(state).toString(),"RIGHT_PUNCH","alternate hand");
        // An early impact replaces the scheduled contact, freezes, retracts, then frees the arm.
        Object struck=action.getConstructor().newInstance();
        start.invoke(struck,200L); action.getMethod("impact",long.class).invoke(struck,204L);
        eq(tick.invoke(struck,206L),false,"no scheduled contact after an early impact");
        tick.invoke(struck,211L); eq(action.getMethod("idle").invoke(struck),false,"still holding/retracting");
        tick.invoke(struck,212L); eq(action.getMethod("idle").invoke(struck),true,"hold + retract ends the strike");
        // Five sword blows in a row, each from where the last one ends; a pause starts over.
        var sword=new AvatarAction();
        long at=300;
        for(int i=0;i<6;i++){
            if(i>0)at+=AvatarCombatRules.slashChain(sword.slash());
            if(i>0)eq(sword.startSlash(at-1),false,"no blow before the chain opens");
            eq(sword.startSlash(at),true,"blow "+i);eq(sword.slash(),i%5+1,"order of the blows");sword.advance(at+3);
        }
        for(long t=350;t<380;t++)sword.advance(t);
        eq(sword.startSlash(390),true,"after a pause");eq(sword.slash(),1,"from the first blow again");
        // Straight, hook, from above, and again.
        var fists=new AvatarAction();String seen="";
        for(long t=400;t<452;t+=13){fists.startFist(t);seen+=fists.kind()+" ";fists.advance(t+12);}
        eq(seen,"RIGHT_PUNCH HOOK OVERHEAD RIGHT_PUNCH ","the bone fists take turns");
        float all=0;for(int i=1;i<=5;i++)all+=AvatarCombatRules.slashWeight(i);
        eq(Math.round(all*10),58,"the five blows together weigh what they did");
        verifyAuthoredMesh();
        System.out.println("Avatar combat rule and timing regression checks passed");
    }
    private static void eq(Object got,Object want,String message){if(!got.equals(want))throw new AssertionError(message+": "+got+" != "+want);}
    private static com.google.gson.JsonObject json(String path){
        var stream=AvatarRulesRegressionTest.class.getResourceAsStream("/assets/naruto_shinobi_nations/"+path);
        if(stream==null)throw new AssertionError("Missing "+path);
        return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
    }
    private static void verifyAuthoredMesh(){
        String[] clips={"idle","walk","run","jump","glide","wingbeat","dive_prepare","dive","recover","landing"};
        for(String rig:new String[]{"susanoo_1","susanoo_2","susanoo_3","susanoo_4","susanoo_5","susanoo_6","wood_human"}){
            var animations=json("animations/avatars/"+rig+".animation.json").getAsJsonObject("animations");
            for(String clip:clips){
                var a=animations.getAsJsonObject("animation.avatar."+clip);
                if(a==null)throw new AssertionError(rig+" lacks "+clip);
                for(var bone:a.getAsJsonObject("bones").entrySet())
                    for(var channel:bone.getValue().getAsJsonObject().entrySet())
                        for(var key:channel.getValue().getAsJsonObject().entrySet())
                            for(var v:key.getValue().getAsJsonArray())if(!Double.isFinite(v.getAsDouble()))throw new AssertionError("Nonfinite pose "+rig+" "+clip);
            }
            if(rig.compareTo("susanoo_3")>=0&&!rig.equals("wood_human")){   // stages 3-6 fight with the sword
                for(int i=1;i<=5;i++)if(!animations.has("animation.avatar.slash_"+i))throw new AssertionError(rig+" lacks blow "+i);
                for(var grip:SusanooLook.Grip.values()){   // every way of fighting has all its clips, as long as the server counts
                    var own=json("animations/avatars/"+rig+grip.suffix+".animation.json").getAsJsonObject("animations");
                    for(String clip:clips)if(!own.has("animation.avatar."+clip))throw new AssertionError(rig+grip.suffix+" lacks "+clip);
                    for(int i=1;i<=5;i++)eq(own.getAsJsonObject("animation.avatar.slash_"+i).get("animation_length").getAsDouble(),AvatarCombatRules.slashTicks(i)/20d,rig+grip.suffix+" blow "+i+" and server duration");
                }
                if(rig.equals("susanoo_6")&&!animations.has("animation.avatar.cut"))throw new AssertionError("no mountain cut");
                continue;
            }
            for(String fist:rig.equals("wood_human")?new String[]{"left_punch","right_punch"}:new String[]{"right_punch","hook","overhead"})if(!animations.has("animation.avatar."+fist))throw new AssertionError(rig+" lacks "+fist);
            if(rig.equals("susanoo_1"))continue;
            var punch=animations.getAsJsonObject("animation.avatar.left_punch");
            eq(punch.get("animation_length").getAsDouble(),AvatarCombatRules.PUNCH_TICKS/20d,rig+" attack and server duration");
            var arm=punch.getAsJsonObject("bones").getAsJsonObject("arm_left").get("rotation");
            double swing=Math.abs(AvatarPoseSampler.sample(arm,AvatarCombatRules.CONTACT_TICK/20d)[0]-AvatarPoseSampler.sample(arm,0)[0]);
            if(swing<30)throw new AssertionError(rig+" fist barely moves by the contact frame");
            // The fist sample point is the first cube of hand_<side>.
            var bones=bones(rig);
            for(String side:new String[]{"left","right"})
                if(!bones.containsKey("hand_"+side)||bones.get("hand_"+side).getAsJsonArray("cubes").isEmpty())throw new AssertionError(rig+" hand_"+side+" has no fist cube");
        }
        verifyRigidSwordGrip();
    }
    private static java.util.Map<String,com.google.gson.JsonObject> bones(String rig){
        var map=new java.util.HashMap<String,com.google.gson.JsonObject>();
        for(var b:json("geo/avatars/"+rig+".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones"))
            map.put(b.getAsJsonObject().get("name").getAsString(),b.getAsJsonObject());
        return map;
    }
    // Swords must hang off their hand bone so every animation carries them inside the fist.
    private static void verifyRigidSwordGrip(){
        for(String rig:new String[]{"susanoo_5","susanoo_6"}){
            var bones=bones(rig);
            for(String side:new String[]{"left","right"}){
                var sword=bones.get("sword_"+side);
                if(sword==null||!sword.get("parent").getAsString().equals("hand_"+side)||bones.values().stream().noneMatch(b->b.has("parent")&&b.get("parent").getAsString().equals("sword_"+side)))
                    throw new AssertionError(rig+" sword_"+side+" is not held by hand_"+side);
            }
        }
    }
}
