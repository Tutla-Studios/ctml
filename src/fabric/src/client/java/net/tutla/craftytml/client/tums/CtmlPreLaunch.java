package net.tutla.craftytml.client.tums;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Teaches tums the {@code ctml} effect. Tums starts reading its scripts from its own main entrypoint, which may well run
 * before ours, so this cannot wait for one.
 */
public final class CtmlPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch(){
        CtmlEffect.register();
    }
}
