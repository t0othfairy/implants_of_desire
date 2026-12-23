package com.toothfairy.implantsofdesire.client;

import java.lang.reflect.Method;

/** Asks Iris, if it is installed, what it is doing. */
final class Shaderpacks {
	private static Object api;
	private static Method inUse;
	private static Method shadowPass;

	static {
		try {
			Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			api = type.getMethod("getInstance").invoke(null);
			inUse = type.getMethod("isShaderPackInUse");
			shadowPass = type.getMethod("isRenderingShadowPass");
		} catch (ReflectiveOperationException e) {
			api = null;
		}
	}

	private static boolean ask(Method method) {
		try {
			return api != null && (Boolean) method.invoke(api);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}

	static boolean inUse() {
		return ask(inUse);
	}

	static boolean shadowPass() {
		return ask(shadowPass);
	}
}
