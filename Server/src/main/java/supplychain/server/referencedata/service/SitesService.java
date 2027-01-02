package supplychain.server.referencedata.service;

import org.springframework.stereotype.Service;
import supplychain.server.referencedata.domain.Site;
import supplychain.server.referencedata.repository.SitesRepository;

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
