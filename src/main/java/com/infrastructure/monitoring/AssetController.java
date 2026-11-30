
package com.infrastructure.monitoring;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/assets")
public class AssetController {

    private final AssetRepository assetRepository;

    public AssetController(AssetRepository assetRepository) {
        this.assetRepository = assetRepository;
    }

    // Add a new asset
    @PostMapping
    public Asset addAsset(@RequestBody Asset asset) {
        asset.setState("Karnataka");
        return assetRepository.save(asset);
    }

    // Get all assets
    @GetMapping
    public List<Asset> getAllAssets() {
        return assetRepository.findAll();
    }

    // Get asset by ID
    @GetMapping("/{id}")
    public Asset getAssetById(@PathVariable Long id) {
        return assetRepository.findById(id).orElse(null);
    }

    // Update an asset
    @PutMapping("/{id}")
    public Asset updateAsset(@PathVariable Long id,
                             @RequestBody Asset updatedAsset) {

        return assetRepository.findById(id).map(asset -> {

            asset.setAssetName(updatedAsset.getAssetName());
            asset.setCategory(updatedAsset.getCategory());

            asset.setState("Karnataka");
            asset.setDistrict(updatedAsset.getDistrict());
            asset.setCity(updatedAsset.getCity());
            asset.setLocation(updatedAsset.getLocation());

            asset.setCondition(updatedAsset.getCondition());

            return assetRepository.save(asset);

        }).orElse(null);
    }

    // Delete an asset
    @DeleteMapping("/{id}")
    public String deleteAsset(@PathVariable Long id) {

        if (!assetRepository.existsById(id)) {
            return "Asset not found";
        }

        assetRepository.deleteById(id);
        return "Asset deleted successfully";
    }
}
