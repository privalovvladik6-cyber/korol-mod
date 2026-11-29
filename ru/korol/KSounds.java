package ru.korol;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class KSounds {
   public static SoundEvent FANFARE;
   public static SoundEvent WHIP;
   public static SoundEvent WHISTLE;
   public static SoundEvent SAD;
   public static SoundEvent CHOP;
   public static SoundEvent PLIERS;
   public static SoundEvent POP;
   public static SoundEvent SNEEZE;
   public static SoundEvent LAUGH;
   public static SoundEvent SNORE;

   private static SoundEvent reg(String name) {
      Identifier id = Korol.id(name);
      return (SoundEvent)Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
   }

   public static void init() {
      FANFARE = reg("fanfare");
      WHIP = reg("whip");
      WHISTLE = reg("whistle");
      SAD = reg("sad");
      CHOP = reg("chop");
      PLIERS = reg("pliers");
      POP = reg("pop");
      SNEEZE = reg("sneeze");
      LAUGH = reg("laugh");
      SNORE = reg("snore");
   }
}
