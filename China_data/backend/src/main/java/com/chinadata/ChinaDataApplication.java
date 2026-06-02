package com.chinadata;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@MapperScan("com.chinadata.mapper")
@EnableCaching
public class ChinaDataApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChinaDataApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  项目启动成功   ლ(´ڡ`ლ)ﾞ \n" +
                "   ___                 ____   _                  \n" +
                "  / _ \\  _ __    ___  |  _ \\ (_)  ___   ___  ___ \n" +
                " | | | || '_ \\  / _ \\ | |_) || | / _ \\ / __|/ _ \\\n" +
                " | |_| || | | ||  __/ |  __/ | ||  __/| (__|  __/\n" +
                "  \\___/ |_| |_| \\___| |_|    |_| \\___| \\___|\\___|\n" +
                "                                                 ");
    }
}
