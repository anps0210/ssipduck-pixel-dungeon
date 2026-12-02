package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.noosa.TextureFilm;

public class VendingMachineSprite extends MobSprite {
    public VendingMachineSprite() {
        texture("sprites/vending-machine.png");
        TextureFilm film = new TextureFilm(texture, 32, 32);
        idle = new Animation(6, true);
        idle.frames(film, 0, 1, 2, 3, 4, 5);
        run = idle.clone();
        attack = idle.clone();
        die = idle.clone();
        idle();
    }
    // The front panel must not turn/mirror when someone interacts.
    @Override public void turnTo(int from, int to) { flipHorizontal = false; }
}
