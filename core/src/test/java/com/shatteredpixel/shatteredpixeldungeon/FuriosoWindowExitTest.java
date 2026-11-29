package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndFurioso;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import org.junit.Test;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

public class FuriosoWindowExitTest {
    private static void field(Class<?> owner,Object target,String name,Object value)throws Exception{
        Field f=owner.getDeclaredField(name);f.setAccessible(true);f.set(target,value);
    }
    @Test public void actualWindowHideDisposesBeforeResumingAndOnlyOnce() throws Exception {
        // Exercise the real Window/Group cleanup without constructing GL textures.
        Field uf=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");uf.setAccessible(true);
        sun.misc.Unsafe unsafe=(sun.misc.Unsafe)uf.get(null);
        Application app=Gdx.app;Hero oldHero=Dungeon.hero;
        Field instance=Game.class.getDeclaredField("instance");instance.setAccessible(true);Object oldGame=instance.get(null);
        List<Runnable> queue=new ArrayList<>();List<String> calls=new ArrayList<>();
        try{
            Gdx.app=(Application)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Application.class},(p,m,a)->{
                if(m.getName().equals("postRunnable"))queue.add((Runnable)a[0]);
                if(m.getName().equals("error"))fail("Unexpected cleanup error: "+java.util.Arrays.toString(a));
                return null;
            });
            Game game=(Game)unsafe.allocateInstance(Game.class);instance.set(null,game);
            field(Game.class,game,"scene",unsafe.allocateInstance(GameScene.class));
            Hero hero=new Hero();hero.HP=hero.HT=10;Dungeon.hero=hero;
            WndFurioso window=(WndFurioso)unsafe.allocateInstance(WndFurioso.class);
            field(Group.class,window,"members",new ArrayList<>());window.active=window.visible=window.exists=true;
            field(WndFurioso.class,window,"hero",hero);
            field(WndFurioso.class,window,"enemy",new Hero());
            field(WndFurioso.class,window,"applied",true);
            field(WndFurioso.class,window,"soundId",-1L);
            field(WndFurioso.class,window,"introSoundId",-1L);
            field(WndFurioso.class,window,"complete",(Runnable)()->calls.add("resume"));
            field(WndFurioso.class,window,"cancel",(Runnable)()->calls.add("cancel"));
            window.add(new Gizmo(){@Override public void destroy(){calls.add("dispose");super.destroy();}});
            Group scene=new Group();scene.add(window);
            window.hide();window.hide();
            assertEquals(1,queue.size());assertTrue(calls.isEmpty());assertTrue(scene.indexOf(window)>=0);
            queue.remove(0).run();
            assertFalse(scene.indexOf(window)>=0);assertEquals(java.util.Arrays.asList("dispose"),calls);
            assertEquals(1,queue.size());queue.remove(0).run();
            assertEquals(java.util.Arrays.asList("dispose","resume"),calls);
            window.destroy();window.hide();assertTrue(queue.isEmpty());assertEquals(2,calls.size());
        }finally{Gdx.app=app;Dungeon.hero=oldHero;instance.set(null,oldGame);}
    }
}
