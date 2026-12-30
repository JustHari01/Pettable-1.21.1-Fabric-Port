package probe;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.ellivers.pettable.Pettable;
import net.ellivers.pettable.config.ModConfig;
import net.minecraft.server.network.*;
import net.minecraft.network.*;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Hand;
import net.minecraft.item.*;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
public class ServerCheck implements DedicatedServerModInitializer {
 static void check(boolean pass,String name){if(!pass)throw new AssertionError(name);}
 public void onInitializeServer(){
  ServerLifecycleEvents.SERVER_STARTED.register(server->{
   var world=server.getOverworld();
   var profile=new GameProfile(UUID.randomUUID(),"PetProbe");
   var player=new ServerPlayerEntity(server,world,profile,net.minecraft.network.packet.c2s.common.SyncedClientOptions.createDefault());
   new ServerPlayNetworkHandler(server,new ClientConnection(NetworkSide.SERVERBOUND),player,ConnectedClientData.createDefault(profile,false));
   world.onPlayerConnected(player);
   var mod=new Pettable();
   player.setPosition(0,100,0);
   var wolf=EntityType.WOLF.create(world);
   wolf.setOwner(player);
   wolf.setHealth(5);player.setHealth(8);
   wolf.setPosition(20,100,0);
   check(!mod.pet(player,wolf),"range");
   wolf.setPosition(1,100,0);
   player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Items.APPLE));
   check(!mod.pet(player,wolf),"hand");
   player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
   check(!Pettable.eligible(player,EntityType.ZOMBIE.create(world)),"hostile");
   var bear=EntityType.POLAR_BEAR.create(world);
   check(!Pettable.eligible(player,bear),"adult");
   bear.setBaby(true);
   check(Pettable.eligible(player,bear),"baby");
   check(wolf.isOwner(player),"owner lookup");
   check(mod.pet(player,wolf),"pet");
   check(wolf.getHealth()==7 && player.getHealth()==10,"healing");
   check(!mod.pet(player,wolf),"cooldown");
   server.getSaveProperties().getMainWorldProperties().setTime(world.getTime()+ModConfig.petting_cooldown);
   ModConfig.heal_owner=false;
   check(mod.pet(player,wolf)&&wolf.getHealth()==7 && player.getHealth()==10,"healing disabled");
   world.removePlayer(player,net.minecraft.entity.Entity.RemovalReason.DISCARDED);
   System.out.println("PASS range, hands, hostile, adult and baby tags, owner healing, cooldown and config");
  });
 }
}

