package com.fileioserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;


@SpringBootApplication
@MapperScan("com.fileioserver.**.mapper")
public class FileIOServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FileIOServerApplication.class, args);
    }

}