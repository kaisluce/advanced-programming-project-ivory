package supplychain.service;

import org.springframework.stereotype.Service;
import supplychain.model.Site;
import supplychain.repository.SitesRepository;

import java.util.List;
import java.util.Optional;

@Service
public class SitesService {

    private final SitesRepository sitesRepository;

    public SitesService(SitesRepository sitesRepository) {
        this.sitesRepository = sitesRepository;
    }

    public List<Site> getAll() {
        return sitesRepository.findAll();
    }

    public Optional<Site> getById(Long siteId) {
        return sitesRepository.findById(siteId);
    }
}
