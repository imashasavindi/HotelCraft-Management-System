package com.hotelcraft.controller;

import com.hotelcraft.model.Supplier;
import com.hotelcraft.model.Contract;
import com.hotelcraft.model.SupplierOrder;
import com.hotelcraft.repository.SupplierRepository;
import com.hotelcraft.repository.ContractRepository;
import com.hotelcraft.repository.SupplierOrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.annotation.PostConstruct;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/suppliers")
public class SupplierController {

    @Autowired
    private SupplierRepository supplierRepository;

    @Autowired
    private ContractRepository contractRepository;

    @Autowired
    private SupplierOrderRepository supplierOrderRepository;

    @PostConstruct
    public void initData() {
        if (supplierRepository.count() == 0) {
            List<Supplier> suppliers = new ArrayList<>();
            suppliers.add(new Supplier("Fresh Farms Ltd.", "Produce", "ACTIVE", 0.97, 142, 4.9, "FF"));
            suppliers.add(new Supplier("Premium Beverages", "Beverages", "ACTIVE", 0.91, 87, 4.2, "PB"));
            suppliers.add(new Supplier("CleanPro Supplies", "Linen & Amenities", "REVIEW", 0.88, 45, 3.8, "CP"));
            suppliers.add(new Supplier("EcoClean Solutions", "Cleaning", "ACTIVE", 0.91, 63, 4.0, "EC"));
            suppliers.add(new Supplier("TechServ Lanka", "Technology", "ACTIVE", 1.0, 27, 4.8, "TS"));
            suppliers.add(new Supplier("Lanka Dairy", "Food & Beverage", "ACTIVE", 0.95, 58, 4.6, "LD"));
            supplierRepository.saveAll(suppliers);

            List<Contract> contracts = new ArrayList<>();
            Supplier ff = suppliers.get(0);
            Supplier pb = suppliers.get(1);
            Supplier ec = suppliers.get(3);
            Supplier cp = suppliers.get(2);
            Supplier ts = suppliers.get(4);

            contracts.add(new Contract("Annual Supply Agreement", ff, 85000.0, LocalDate.of(2024, 12, 31), "ACTIVE"));
            contracts.add(new Contract("Distribution Contract", pb, 42000.0, LocalDate.of(2025, 3, 1), "PENDING"));
            contracts.add(new Contract("SLA Agreement", ec, 18000.0, LocalDate.of(2024, 12, 31), "APPROVED"));
            contracts.add(new Contract("Linen Supply Contract", cp, 24500.0, LocalDate.of(2024, 8, 1), "EXPIRED"));
            contracts.add(new Contract("POS Maintenance", ts, 12000.0, LocalDate.of(2025, 1, 1), "ACTIVE"));
            contractRepository.saveAll(contracts);

            List<SupplierOrder> orders = new ArrayList<>();
            orders.add(new SupplierOrder("ORD-841", "Fresh Tomatoes", "25 kg", "NEW"));
            orders.add(new SupplierOrder("ORD-842", "Basmati Rice", "50 kg", "PROCESSING"));
            orders.add(new SupplierOrder("ORD-838", "Sparkling Water", "300 units", "DELIVERED"));
            orders.add(new SupplierOrder("ORD-835", "Bleach Solution", "10 L", "NEW"));
            supplierOrderRepository.saveAll(orders);
        }
    }

    @GetMapping
    public String listSuppliers(Model model) {
        List<Supplier> suppliers = supplierRepository.findAll();

        long activeCount = suppliers.stream().filter(s -> "ACTIVE".equals(s.getStatus())).count();
        long reviewCount = suppliers.stream().filter(s -> "REVIEW".equals(s.getStatus())).count();
        double avgRating = suppliers.stream().mapToDouble(Supplier::getRating).average().orElse(0.0);

        model.addAttribute("suppliers", suppliers);
        model.addAttribute("activePage", "suppliers");
        model.addAttribute("totalSuppliers", suppliers.size());
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("reviewCount", reviewCount);
        model.addAttribute("avgRating", Math.round(avgRating * 10.0) / 10.0);
        return "suppliers/list";
    }

    @GetMapping("/new")
    public String showAddForm(Model model) {
        model.addAttribute("supplier", new Supplier());
        model.addAttribute("activePage", "suppliers");
        return "suppliers/form";
    }

    @PostMapping("/new")
    public String addSupplier(@ModelAttribute Supplier supplier) {
        supplier.setOnTimeRate(1.0);
        supplier.setOrderCount(0);
        supplier.setRating(5.0);
        supplierRepository.save(supplier);
        return "redirect:/suppliers";
    }

    @GetMapping("/contracts")
    public String listContracts(Model model) {
        List<Contract> contracts = contractRepository.findAll();

        long pendingCount = contracts.stream().filter(c -> "PENDING".equals(c.getStatus())).count();
        long approvedCount = contracts.stream().filter(c -> "APPROVED".equals(c.getStatus())).count();
        long activeCount = contracts.stream().filter(c -> "ACTIVE".equals(c.getStatus())).count();
        long expiringCount = contracts.stream()
                .filter(c -> c.getStatus().equals("EXPIRED")
                        || (c.getExpiresAt() != null && c.getExpiresAt().isBefore(LocalDate.now().plusMonths(3))))
                .count();

        model.addAttribute("contracts", contracts);
        model.addAttribute("activePage", "contracts");
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("approvedCount", approvedCount);
        model.addAttribute("activeCount", activeCount);
        model.addAttribute("expiringCount", expiringCount);
        return "suppliers/contracts";
    }

    @GetMapping("/portal")
    public String supplierPortal(Model model) {
        List<SupplierOrder> orders = supplierOrderRepository.findAll();

        List<Map<String, Object>> products = new ArrayList<>();
        products.add(Map.of("name", "Fresh Tomatoes", "price", 2.50, "unit", "kg", "lead", "1 day", "available", true));
        products.add(Map.of("name", "Basmati Rice", "price", 1.80, "unit", "kg", "lead", "2 days", "available", true));
        products.add(
                Map.of("name", "Olive Oil 1L", "price", 8.50, "unit", "bottle", "lead", "3 days", "available", true));
        products.add(Map.of("name", "Bell Peppers", "price", 4.10, "unit", "kg", "lead", "1 day", "available", false));

        model.addAttribute("orders", orders);
        model.addAttribute("products", products);
        model.addAttribute("activePage", "supplier-portal");

        long newOrders = orders.stream().filter(o -> "NEW".equals(o.getStatus())).count();
        long deliveredCount = orders.stream().filter(o -> "DELIVERED".equals(o.getStatus())).count();

        model.addAttribute("newOrders", newOrders);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("activeProducts", 7);
        model.addAttribute("unreadAlerts", 3);
        return "suppliers/portal";
    }
}
