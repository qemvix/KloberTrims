package com.klober.klobertrims.net;

import com.klober.klobertrims.KloberTrims;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Sent once by a modded client after joining. The server only relays cosmetic data to clients
 * that have completed this handshake, so vanilla clients never receive KloberTrims packets.
 */
public record TrimHelloPayload(int protocolVersion) implements CustomPacketPayload {
	public static final int PROTOCOL_VERSION = 1;
	public static final Identifier ID = KloberTrims.id("hello");
	public static final Type<TrimHelloPayload> TYPE = new Type<>(ID);

	public static final StreamCodec<RegistryFriendlyByteBuf, TrimHelloPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT,
			TrimHelloPayload::protocolVersion,
			TrimHelloPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
