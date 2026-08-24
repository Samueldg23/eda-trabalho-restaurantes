package br.edu.reservas.disponibilidade_service;

import org.springframework.boot.CommandLineRunner;

import org.springframework.boot.SpringApplication;

import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class DisponibilidadeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DisponibilidadeServiceApplication.class, args);
    }

    @Bean
    public CommandLineRunner criarMesas(MesaRepository mesaRepository) {
        return args -> {
            if (mesaRepository.count() == 0) {
                mesaRepository.save(new Mesa(1, 2));
                mesaRepository.save(new Mesa(2, 2));
                mesaRepository.save(new Mesa(3, 4));
                mesaRepository.save(new Mesa(4, 4));
                mesaRepository.save(new Mesa(5, 6));
                mesaRepository.save(new Mesa(6, 8));
                System.out.println("Salao criado com 6 mesas");
            }
        };
    }
}