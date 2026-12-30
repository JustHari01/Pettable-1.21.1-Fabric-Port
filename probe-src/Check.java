package probe;
import net.ellivers.pettable.PetPayload;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
public class Check implements net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint {
 public void onPreLaunch(){
  try {
   net.minecraft.SharedConstants.createGameVersion();
   net.minecraft.Bootstrap.initialize();
   var hud=Class.forName("net.minecraft.client.gui.hud.InGameHud",false,getClass().getClassLoader());
   if(!net.ellivers.pettable.mixin.InGameHudAccessor.class.isAssignableFrom(hud)) throw new AssertionError();
   for(int i:new int[]{0,1,127,128,65536,Integer.MAX_VALUE})for(boolean h:new boolean[]{true,false}){
    var packet=new PetPayload(i,1234,h);
    var buf=new RegistryByteBuf(io.netty.buffer.Unpooled.buffer(),DynamicRegistryManager.EMPTY);
    try {
     PetPayload.CODEC.encode(buf,packet);
     if(!packet.equals(PetPayload.CODEC.decode(buf)) || buf.isReadable())throw new AssertionError();
    }finally{buf.release();}
   }
   System.out.println("PASS HUD accessor and 12 packet round trips");
   Runtime.getRuntime().halt(0);
  }catch(Throwable t){t.printStackTrace();Runtime.getRuntime().halt(3);}
 }
}
