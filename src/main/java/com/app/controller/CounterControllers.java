package com.app.controller;

import org.springframework.web.bind.annotation.GetMapping;

public class CounterControllers {
      @GetMapping("/counter")
    public String counterPage() {
        return "counter/counter";
    }
}
