package supplychain.server.referencedata.service;

import org.springframework.stereotype.Service;
import supplychain.server.referencedata.domain.Batch;
import supplychain.server.referencedata.repository.BatchesRepository;

import java.util.List;
import java.util.Optional;

@Service
public class BatchesService {
    private final BatchesRepository batchesRepository;

    public BatchesService (BatchesRepository BatchesRepository) {
        this.batchesRepository = BatchesRepository;
    }

    public List<Batch> getAll() {
        return batchesRepository.findAll();
    }

    public Optional<Batch> getById(Long BatchId) {
        return batchesRepository.findById(BatchId);
    }
}
