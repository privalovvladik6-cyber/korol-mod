package ru.korol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class KConfig {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   public int configVersion = 0;
   public int firstDecreeSec = 90;
   public int decreeEverySecMin = 15;
   public int decreeEverySecMax = 25;
   public int decreeLastSecMin = 150;
   public int decreeLastSecMax = 210;
   public int maxActive = 1;
   public int sentenceSecMin = 60;
   public int sentenceSecMax = 110;
   public int immunitySec = 25;
   public double upgraderConfiscateChance = 0.2;
   public int finaleMinutes = 88;
   public int territoryDistance = 150;
   public int finaleArrests = 7;
   public List<String> disabled = new ArrayList();

   public static KConfig load() {
      Path p = FabricLoader.getInstance().getConfigDir().resolve("korol.json");
      KConfig c = new KConfig();

      try {
         if (Files.exists(p, new LinkOption[0])) {
            KConfig r = (KConfig)GSON.fromJson(Files.readString(p), KConfig.class);
            if (r != null) {
               c = r;
            }

            if (c.disabled == null) {
               c.disabled = new ArrayList();
            }

            if (c.configVersion < 2) {
               KConfig d = new KConfig();
               c.decreeEverySecMin = d.decreeEverySecMin;
               c.decreeEverySecMax = d.decreeEverySecMax;
               c.decreeLastSecMin = d.decreeLastSecMin;
               c.decreeLastSecMax = d.decreeLastSecMax;
               c.maxActive = d.maxActive;
               c.finaleArrests = d.finaleArrests;
               c.configVersion = 2;
            }
         } else {
            c.configVersion = 2;
         }

         Files.writeString(p, GSON.toJson(c));
      } catch (Exception e) {
         Korol.LOG.warn("config/korol.json не прочитан", e);
      }

      return c;
   }
}
