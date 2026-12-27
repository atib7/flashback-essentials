package com.flashbackessentials.pov;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.math.BlockPos;

public final class PovPage {
   public static final int SIGN = 0;
   public static final int BOOK = 1;
   public static final int READ = 2;
   public int kind;
   public int serial;
   public BlockPos pos = BlockPos.ORIGIN;
   public String block = "";
   public boolean front = true;
   public final List<String> texts = new ArrayList<>();
   public final List<Text> bookPages = new ArrayList<>();
   public int current;
   public int cursor;
   public int selection;
   public boolean signing;
   public String title = "";
   public int height;

   public PovPage copy() {
      PovPage p = new PovPage();
      p.kind = this.kind;
      p.serial = this.serial;
      p.pos = this.pos;
      p.block = this.block;
      p.front = this.front;
      p.texts.addAll(this.texts);
      p.bookPages.addAll(this.bookPages);
      p.current = this.current;
      p.cursor = this.cursor;
      p.selection = this.selection;
      p.signing = this.signing;
      p.title = this.title;
      p.height = this.height;
      return p;
   }

   public void write(RegistryByteBuf buf) {
      buf.writeVarInt(this.kind);
      buf.writeVarInt(this.serial);
      buf.writeBlockPos(this.pos);
      buf.writeString(this.block);
      buf.writeBoolean(this.front);
      buf.writeVarInt(this.texts.size());

      for (String text : this.texts) {
         buf.writeString(text, 4096);
      }

      buf.writeVarInt(this.bookPages.size());

      for (Text page : this.bookPages) {
         TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.encode(buf, page);
      }

      buf.writeVarInt(this.current);
      buf.writeVarInt(this.cursor);
      buf.writeVarInt(this.selection);
      buf.writeBoolean(this.signing);
      buf.writeString(this.title);
      buf.writeVarInt(this.height);
   }

   public static PovPage read(RegistryByteBuf buf) {
      PovPage p = new PovPage();
      p.kind = buf.readVarInt();
      p.serial = buf.readVarInt();
      p.pos = buf.readBlockPos();
      p.block = buf.readString();
      p.front = buf.readBoolean();
      int texts = Math.min(buf.readVarInt(), 1024);

      for (int i = 0; i < texts; i++) {
         p.texts.add(buf.readString(4096));
      }

      int pages = Math.min(buf.readVarInt(), 1024);

      for (int i = 0; i < pages; i++) {
         p.bookPages.add(TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC.decode(buf));
      }

      p.current = buf.readVarInt();
      p.cursor = buf.readVarInt();
      p.selection = buf.readVarInt();
      p.signing = buf.readBoolean();
      p.title = buf.readString();
      p.height = buf.readVarInt();
      return p;
   }
}
