package com.ccfurniture.platform;

//#if MC >= 12100
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** 1.21 wants a typed payload for every packet; ours all carry the bytes of an ordinary buffer. */
public record Payload(CustomPayload.Id<Payload> id, byte[] data) implements CustomPayload {
	public static Payload of(Identifier channel, PacketByteBuf buf) {
		byte[] data = new byte[buf.readableBytes()];
		buf.getBytes(buf.readerIndex(), data);
		return new Payload(new CustomPayload.Id<>(channel), data);
	}

	public static PacketCodec<PacketByteBuf, Payload> codec(CustomPayload.Id<Payload> id) {
		return CustomPayload.codecOf((payload, buf) -> buf.writeByteArray(payload.data()),
			buf -> new Payload(id, buf.readByteArray()));
	}

	public PacketByteBuf buf() {
		return new PacketByteBuf(Unpooled.wrappedBuffer(data));
	}

	@Override
	public CustomPayload.Id<Payload> getId() {
		return id;
	}
}
//#endif
