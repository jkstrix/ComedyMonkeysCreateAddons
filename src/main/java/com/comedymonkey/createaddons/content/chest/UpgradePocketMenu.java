package com.comedymonkey.createaddons.content.chest;

import org.jetbrains.annotations.Nullable;

/** A chest-style menu that may have an {@link UpgradePocket} beside it (not on a contraption). */
public interface UpgradePocketMenu {
	@Nullable
	UpgradePocket pocket();
}
