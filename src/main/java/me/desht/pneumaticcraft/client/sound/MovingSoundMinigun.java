package me.desht.pneumaticcraft.client.sound;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public abstract class MovingSoundMinigun extends AbstractTickableSoundInstance {
    protected MovingSoundMinigun(SoundEvent soundEvent, SoundSource soundSource) {
        super(soundEvent, soundSource, net.minecraft.util.RandomSource.create());
    }
}
