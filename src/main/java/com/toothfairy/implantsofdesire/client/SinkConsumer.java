package com.toothfairy.implantsofdesire.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Swallows geometry we do not want (armour, held items, name tags). */
class SinkConsumer implements VertexConsumer {
	static final VertexConsumer NOTHING = new SinkConsumer();

	@Override
	public VertexConsumer addVertex(float x, float y, float z) {
		return this;
	}

	@Override
	public VertexConsumer setColor(int r, int g, int b, int a) {
		return this;
	}

	@Override
	public VertexConsumer setUv(float u, float v) {
		return this;
	}

	@Override
	public VertexConsumer setUv1(int u, int v) {
		return this;
	}

	@Override
	public VertexConsumer setUv2(int u, int v) {
		return this;
	}

	@Override
	public VertexConsumer setNormal(float x, float y, float z) {
		return this;
	}
}
