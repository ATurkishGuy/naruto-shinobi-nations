package org.narutoshinobinations.mod;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.*;
import net.minecraftforge.gametest.*;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.object.*;

/** Actual GeckoLib JSON loading/baking, using the shipped classpath assets without a screen. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AvatarAssetGameTests {
    @GameTest(templateNamespace="forge",template="empty",timeoutTicks=40,batch="avatar_asset_bake")
    public static void exportedAvatarsBakeWithInstalledGeckoLib(GameTestHelper h){
        ResourceManager resources=new ResourceManager(){
            @Override public Set<String> getNamespaces(){return Set.of(NarutoShinobiNationsMod.MOD_ID);}
            @Override public Optional<Resource> getResource(ResourceLocation id){
                String path="/assets/"+id.getNamespace()+"/"+id.getPath();
                return AvatarAssetGameTests.class.getResource(path)==null?Optional.empty():Optional.of(new Resource(null,()->AvatarAssetGameTests.class.getResourceAsStream(path)));
            }
            @Override public List<Resource> getResourceStack(ResourceLocation id){return getResource(id).stream().toList();}
            @Override public Map<ResourceLocation,Resource> listResources(String prefix,Predicate<ResourceLocation> filter){return Map.of();}
            @Override public Map<ResourceLocation,List<Resource>> listResourceStacks(String prefix,Predicate<ResourceLocation> filter){return Map.of();}
            @Override public Stream<PackResources> listPacks(){return Stream.empty();}
        };
        for(String name:List.of("susanoo_1","susanoo_2","susanoo_3","susanoo_4","susanoo_5","susanoo_6","wood_human")){
            var location=ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,"geo/avatars/"+name+".geo.json");
            var raw=FileLoader.loadModelFile(location,resources);
            var baked=BakedModelFactory.getForNamespace(location.getNamespace()).constructGeoModel(GeometryTree.fromModel(raw));
            h.assertTrue(!baked.topLevelBones().isEmpty(),"GeckoLib bakes "+name);
            var animation=FileLoader.loadAnimationsFile(ResourceLocation.fromNamespaceAndPath(NarutoShinobiNationsMod.MOD_ID,"animations/avatars/"+name+".animation.json"),resources);
            h.assertTrue(animation!=null,"GeckoLib parses clips for "+name);
        }
        h.succeed();
    }
}
