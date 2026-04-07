package com.loanSystem.service;
import org.springframework.stereotype.Service;
@Service
public class EmiCalculatorService {
    public double calculateEMI(double principal, double annualInterestRate, int tenureMonths) {
        double monthlyRate = annualInterestRate / 12.0 / 100.0;
        if (monthlyRate == 0) return principal / tenureMonths;
        double onePlusRPowerN = Math.pow(1 + monthlyRate, tenureMonths);
        double emi = (principal * monthlyRate * onePlusRPowerN) / (onePlusRPowerN - 1);
        return Math.round(emi * 100.0) / 100.0;
    }
    public double calculateTotalAmount(double principal, double annualInterestRate, int tenureMonths) {
        double emi = calculateEMI(principal, annualInterestRate, tenureMonths);
        return Math.round(emi * tenureMonths * 100.0) / 100.0;
    }
    public double calculateTotalInterest(double principal, double annualInterestRate, int tenureMonths) {
        double totalAmount = calculateTotalAmount(principal, annualInterestRate, tenureMonths);
        return Math.round((totalAmount - principal) * 100.0) / 100.0;
    }
}
