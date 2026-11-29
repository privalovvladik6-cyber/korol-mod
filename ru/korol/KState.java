package ru.korol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class KState {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   public List<Active> active = new ArrayList();
   public long untilNext = 1800L;
   public List<String> order = new ArrayList();
   public int orderIndex = 0;
   public boolean paused = false;
   public long totalTicks = 0L;
   public boolean finaleDone = false;
   public int[] territory;
   public boolean built = false;
   public int sitesVersion = 0;
   public int[] square;
   public int[] castle;
   public List<int[]> protectedBoxes = new ArrayList();
   public int statues = 0;
   public long nextStatueAt = 14400L;
   public long nextVoiceAt = 4800L;
   public boolean throneInvited = false;
   public int[] toilet;
   public int[] plaza;
   public int[] cannon;
   public boolean streetBuilt = false;
   public boolean travelConverted = false;
   public int[] bell;
   public Map<String, PlayerRec> players = new HashMap();
   public transient Path path;

   public PlayerRec rec(String uuid) {
      return (PlayerRec)this.players.computeIfAbsent(uuid, (k) -> new PlayerRec());
   }

   public boolean isActive(String id) {
      for(Active a : this.active) {
         if (a.id.equals(id)) {
            return true;
         }
      }

      return false;
   }

   public static KState load(Path path) {
      KState s = new KState();

      try {
         if (Files.exists(path, new LinkOption[0])) {
            KState r = (KState)GSON.fromJson(Files.readString(path), KState.class);
            if (r != null) {
               s = r;
            }
         }
      } catch (Exception e) {
         Korol.LOG.warn("korol.json не прочитан", e);
      }

      if (s.active == null) {
         s.active = new ArrayList();
      }

      if (s.order == null) {
         s.order = new ArrayList();
      }

      if (s.players == null) {
         s.players = new HashMap();
      }

      if (s.protectedBoxes == null) {
         s.protectedBoxes = new ArrayList();
      }

      for(PlayerRec r : s.players.values()) {
         if (r.stored == null) {
            r.stored = new ArrayList();
         }

         if (r.lastCrime == null) {
            r.lastCrime = "";
         }
      }

      s.path = path;
      return s;
   }

   public void save() {
      if (this.path != null) {
         try {
            Files.writeString(this.path, GSON.toJson(this));
         } catch (Exception e) {
            Korol.LOG.warn("korol.json не сохранён", e);
         }

      }
   }

   public static final class Active {
      public String id;
      public long ticksLeft;

      public Active() {
      }

      public Active(String id, long t) {
         this.id = id;
         this.ticksLeft = t;
      }
   }

   public static final class PlayerRec {
      public long servedTicks;
      public int arrests;
      public int quarryVisits;
      public boolean welcomed;
      public List<JsonElement> stored = new ArrayList();
      public int taxPaid;
      public long taxDeadline;
      public String lastCrime = "";
   }
}
