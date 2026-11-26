package com.klober.klobertrims.net;

import com.klober.klobertrims.KloberTrims;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to modded client: stop showing a player's shared trim (they disabled sharing). */
public record TrimClearPayload(String owner) implements CustomPacketPayload {
	public static final Identifier ID = KloberTrims.id("clear");
	public static final Type<TrimClearPayload> TYPE = new Type<>(ID);

	public static final StreamCodec<RegistryFriendlyByteBuf, TrimClearPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8,
			TrimClearPayload::owner,
			TrimClearPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
