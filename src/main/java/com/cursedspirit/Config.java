package com.cursedspirit;

/** 全局常量配置（后续可换成 Forge 配置文件） */
public final class Config {
    private Config() {}

    /** 每个玩家最多可储存的咒灵数量 */
    public static final int MOB_CAPACITY = 12;

    /** 是否允许捕捉 BOSS 类生物 */
    public static final boolean ALLOW_BOSS = false;

    /** 玩家死亡时是否保留已收服的咒灵 */
    public static final boolean KEEP_ON_DEATH = true;
}
