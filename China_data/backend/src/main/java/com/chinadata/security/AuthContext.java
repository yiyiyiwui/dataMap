package com.chinadata.security;

import com.chinadata.entity.SysUser;

public final class AuthContext {

    private static final ThreadLocal<SysUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {}

    public static void set(SysUser u) { HOLDER.set(u); }

    public static SysUser get() { return HOLDER.get(); }

    public static void clear() { HOLDER.remove(); }
}
