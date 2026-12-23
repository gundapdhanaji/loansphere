package com.loanservicing.auth.internal;
import com.loanservicing.auth.Role;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import java.time.*;
import java.util.*;
@Repository
class AuthSessionStore {
    private final StringRedisTemplate redis; private final JdbcTemplate jdbc; private final long idleMillis;
    AuthSessionStore(StringRedisTemplate redis,JdbcTemplate jdbc,@Value("${app.session.idle-timeout-seconds:600}") long idle){
        if(idle<=0)throw new IllegalArgumentException("Idle timeout must be positive");this.redis=redis;this.jdbc=jdbc;this.idleMillis=Math.multiplyExact(idle,1000);
    }
    private String key(UUID sid){return "loan:auth:session:"+sid;}
    void create(UUID sid,long uid,int version,Instant expires){long remaining=expires.toEpochMilli()-System.currentTimeMillis();if(remaining<=0)throw new IllegalStateException("Token already expired");
        if(!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key(sid),uid+":"+version+":"+expires.toEpochMilli(),Duration.ofMillis(Math.min(idleMillis,remaining)))))throw new IllegalStateException("Session collision");}
    private record State(long uid,int version,long expires){}
    private State parse(String raw){if(raw==null)return null;try{var p=raw.split(":");if(p.length!=3)return null;return new State(Long.parseLong(p[0]),Integer.parseInt(p[1]),Long.parseLong(p[2]));}catch(IllegalArgumentException e){return null;}}
    boolean active(UUID sid,long uid,int version,Role role){var s=parse(redis.opsForValue().get(key(sid)));return s!=null && s.uid==uid && s.version==version && s.expires>System.currentTimeMillis() && Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from auth.users where id=? and enabled=true and token_version=? and role=?)",Boolean.class,uid,version,role.name()));}
    private static final DefaultRedisScript<Long> TOUCH=new DefaultRedisScript<>("if redis.call('GET',KEYS[1]) ~= ARGV[1] then return 0 end local t=redis.call('TIME') local now=t[1]*1000+math.floor(t[2]/1000) local remaining=tonumber(ARGV[2])-now if remaining<=0 then redis.call('DEL',KEYS[1]);return 0 end return redis.call('PEXPIRE',KEYS[1],math.min(remaining,tonumber(ARGV[3])))",Long.class);
    private static final DefaultRedisScript<Long> REVOKE=new DefaultRedisScript<>("if redis.call('GET',KEYS[1]) == ARGV[1] then return redis.call('DEL',KEYS[1]) end return 0",Long.class);
    boolean touch(UUID sid,long uid){String raw=redis.opsForValue().get(key(sid));var s=parse(raw);if(s==null||s.uid!=uid||!Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from auth.users where id=? and enabled=true and token_version=?)",Boolean.class,uid,s.version)))return false;
        return Long.valueOf(1).equals(redis.execute(TOUCH,List.of(key(sid)),raw,Long.toString(s.expires),Long.toString(idleMillis)));}
    void revoke(UUID sid,long uid){String raw=redis.opsForValue().get(key(sid));var s=parse(raw);if(s!=null&&s.uid==uid)redis.execute(REVOKE,List.of(key(sid)),raw);}
}
