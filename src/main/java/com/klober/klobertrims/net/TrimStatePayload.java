package com.klober.klobertrims.net;

import com.klober.klobertrims.KloberTrims;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server to modded client: one player's shared cosmetic settings. Only clients that sent
 * {@link TrimHelloPayload} are ever sent this payload.
 */
public record TrimStatePayload(String owner, String json) implements CustomPacketPayload {
	public static final Identifier ID = KloberTrims.id("state");
	public static final Type<TrimStatePayload> TYPE = new Type<>(ID);

	public static final StreamCodec<RegistryFriendlyByteBuf, TrimStatePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8,
			TrimStatePayload::owner,
			ByteBufCodecs.stringUtf8(16_384),
			TrimStatePayload::json,
			TrimStatePayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
