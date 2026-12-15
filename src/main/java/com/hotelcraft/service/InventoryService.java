package com.hotelcraft.service;

import com.hotelcraft.model.InventoryMovement;
import com.hotelcraft.model.Product;
import com.hotelcraft.model.ProductMaterial;
import com.hotelcraft.model.RawMaterial;
import com.hotelcraft.repository.InventoryMovementRepository;
import com.hotelcraft.repository.ProductMaterialRepository;
import com.hotelcraft.repository.ProductRepository;
import com.hotelcraft.repository.RawMaterialRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private RawMaterialRepository rawMaterialRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private ProductMaterialRepository productMaterialRepository;

    // Product methods
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

    public void saveProduct(Product product) {
        updateProductStatus(product);
        productRepository.save(product);
    }

    public Product findProductByName(String name) {
        return productRepository.findByNameIgnoreCase(name).orElse(null);
    }

    @Transactional
    public void updateProductStock(Long productId, Integer newQuantity, String remarks, String customerName) {
        Product product = getProductById(productId);
        if (product == null) return;

        int oldQuantity = product.getQuantity();
        int diff = newQuantity - oldQuantity;

        if (diff == 0) return;

        product.setQuantity(newQuantity);
        updateProductStatus(product);
        productRepository.save(product);

        String type = diff > 0 ? "PRODUCTION" : "DELIVERY";
        if (remarks != null && remarks.toLowerCase().contains("adjustment")) {
            type = "ADJUSTMENT";
        }

        // Record movement
        InventoryMovement movement = new InventoryMovement(product, diff, type, remarks, customerName);
        inventoryMovementRepository.save(movement);

        // If it's production (increase), deduct raw materials if BOM exists
        if (diff > 0) {
            List<ProductMaterial> materials = productMaterialRepository.findByProduct(product);
            for (ProductMaterial pm : materials) {
                RawMaterial rm = pm.getRawMaterial();
                int totalNeeded = pm.getQuantityRequired() * diff;
                rm.setQuantity(rm.getQuantity() - totalNeeded);
                updateRawMaterialStatus(rm);
                rawMaterialRepository.save(rm);

                // Record consumption movement
                InventoryMovement rmMovement = new InventoryMovement(rm, -totalNeeded, "CONSUMPTION", 
                    "Consumed for production of " + diff + " " + product.getName());
                inventoryMovementRepository.save(rmMovement);
            }
        }
    }

    private void updateProductStatus(Product product) {
        if (product.getQuantity() != null) {
            if (product.getQuantity() <= 0) {
                product.setStatus("Out of Stock");
            } else if (product.getQuantity() < 15) {
                product.setStatus("Low Stock");
            } else {
                product.setStatus("In Stock");
            }
        }
    }

    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }

    @Transactional
    public void mergeDuplicateProducts() {
        List<Product> all = productRepository.findAll();
        java.util.Map<String, List<Product>> grouped = all.stream()
            .collect(java.util.stream.Collectors.groupingBy(p -> p.getName().toLowerCase()));

        for (List<Product> group : grouped.values()) {
            if (group.size() > 1) {
                // Keep the one with the highest ID (most recent)
                Product survivor = group.stream().max(java.util.Comparator.comparing(Product::getId)).get();
                int totalQuantity = survivor.getQuantity();

                for (Product duplicate : group) {
                    if (duplicate.getId().equals(survivor.getId())) continue;

                    totalQuantity += duplicate.getQuantity();

                    // Re-associate movements
                    List<InventoryMovement> movements = inventoryMovementRepository.findByProductId(duplicate.getId(), Sort.unsorted());
                    for (InventoryMovement m : movements) {
                        m.setProduct(survivor);
                        inventoryMovementRepository.save(m);
                    }

                    // Re-associate BOM items
                    List<ProductMaterial> bomItems = productMaterialRepository.findByProductId(duplicate.getId());
                    for (ProductMaterial pm : bomItems) {
                        pm.setProduct(survivor);
                        productMaterialRepository.save(pm);
                    }

                    productRepository.delete(duplicate);
                }

                survivor.setQuantity(totalQuantity);
                updateProductStatus(survivor);
                productRepository.save(survivor);
            }
        }
    }

    // Raw Material methods
    public List<RawMaterial> getAllRawMaterials() {
        return rawMaterialRepository.findAll();
    }

    public RawMaterial getRawMaterialById(Long id) {
        return rawMaterialRepository.findById(id).orElse(null);
    }

    public void saveRawMaterial(RawMaterial material) {
        updateRawMaterialStatus(material);
        rawMaterialRepository.save(material);
    }

    @Transactional
    public void saveProductWithMaterials(Product product, List<Long> materialIds, List<Integer> quantities) {
        // Save the product first
        saveProduct(product);

        // Save materials
        if (materialIds != null && quantities != null) {
            for (int i = 0; i < materialIds.size(); i++) {
                RawMaterial material = getRawMaterialById(materialIds.get(i));
                if (material != null) {
                    ProductMaterial pm = new ProductMaterial(product, material, quantities.get(i));
                    saveProductMaterial(pm);
                }
            }
        }
    }

    public RawMaterial findRawMaterialByName(String name) {
        return rawMaterialRepository.findByNameIgnoreCase(name).orElse(null);
    }

    @Transactional
    public void updateRawMaterialStock(Long materialId, Integer newQuantity, String remarks) {
        RawMaterial material = getRawMaterialById(materialId);
        if (material == null) return;

        int oldQuantity = material.getQuantity();
        int diff = newQuantity - oldQuantity;

        if (diff == 0) return;

        material.setQuantity(newQuantity);
        updateRawMaterialStatus(material);
        rawMaterialRepository.save(material);

        String type = diff > 0 ? "RESTOCK" : "ADJUSTMENT";
        
        // Record movement
        InventoryMovement movement = new InventoryMovement(material, diff, type, remarks);
        inventoryMovementRepository.save(movement);
    }

    private void updateRawMaterialStatus(RawMaterial material) {
        if (material.getQuantity() != null) {
            if (material.getQuantity() <= 0) {
                material.setStatus("Out of Stock");
            } else if (material.getQuantity() < 50) {
                material.setStatus("Low Stock");
            } else {
                material.setStatus("In Stock");
            }
        }
    }

    // BOM Management
    public List<ProductMaterial> getProductBOM(Long productId) {
        return productMaterialRepository.findByProductId(productId);
    }

    @Transactional
    public void saveProductMaterial(ProductMaterial pm) {
        productMaterialRepository.save(pm);
    }

    @Transactional
    public void deleteProductMaterial(Long id) {
        productMaterialRepository.deleteById(id);
    }

    // History
    public List<InventoryMovement> getProductHistory(Long productId) {
        return inventoryMovementRepository.findByProductId(productId, Sort.by(Sort.Direction.DESC, "timestamp"));
    }

    public List<InventoryMovement> getRawMaterialHistory(Long materialId) {
        return inventoryMovementRepository.findByRawMaterialId(materialId, Sort.by(Sort.Direction.DESC, "timestamp"));
    }

    public void deleteRawMaterial(Long id) {
        rawMaterialRepository.deleteById(id);
    }

    @Transactional
    public void mergeDuplicateRawMaterials() {
        List<RawMaterial> all = rawMaterialRepository.findAll();
        java.util.Map<String, List<RawMaterial>> grouped = all.stream()
            .collect(java.util.stream.Collectors.groupingBy(m -> m.getName().toLowerCase()));

        for (List<RawMaterial> group : grouped.values()) {
            if (group.size() > 1) {
                RawMaterial survivor = group.stream().max(java.util.Comparator.comparing(RawMaterial::getId)).get();
                int totalQuantity = survivor.getQuantity();

                for (RawMaterial duplicate : group) {
                    if (duplicate.getId().equals(survivor.getId())) continue;

                    totalQuantity += duplicate.getQuantity();

                    // Re-associate movements
                    List<InventoryMovement> movements = inventoryMovementRepository.findByRawMaterialId(duplicate.getId(), Sort.unsorted());
                    for (InventoryMovement m : movements) {
                        m.setRawMaterial(survivor);
                        inventoryMovementRepository.save(m);
                    }

                    // Re-associate BOM items where this was a material
                    List<ProductMaterial> bomUses = productMaterialRepository.findAll().stream()
                        .filter(pm -> pm.getRawMaterial().getId().equals(duplicate.getId()))
                        .collect(java.util.stream.Collectors.toList());
                    for (ProductMaterial pm : bomUses) {
                        pm.setRawMaterial(survivor);
                        productMaterialRepository.save(pm);
                    }

                    rawMaterialRepository.delete(duplicate);
                }

                survivor.setQuantity(totalQuantity);
                updateRawMaterialStatus(survivor);
                rawMaterialRepository.save(survivor);
            }
        }
    }

    @Transactional
    public void cleanupUnusedMaterials() {
        List<RawMaterial> all = rawMaterialRepository.findAll();
        for (RawMaterial material : all) {
            // Criteria: 0 quantity AND (no movements recorded)
            List<InventoryMovement> movements = getRawMaterialHistory(material.getId());
            if (material.getQuantity() <= 0 && (movements == null || movements.isEmpty())) {
                // Also check if it's not used in any BOM
                List<ProductMaterial> uses = productMaterialRepository.findAll().stream()
                    .filter(pm -> pm.getRawMaterial().getId().equals(material.getId()))
                    .collect(java.util.stream.Collectors.toList());
                
                if (uses.isEmpty()) {
                    rawMaterialRepository.delete(material);
                }
            }
        }
    }
}
