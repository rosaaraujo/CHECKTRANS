package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.enums.ChecklistExecutionStatus;
import es.araujo.checktrans.domain.enums.ChecklistHeaderType;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateVersionDTO;
import es.araujo.checktrans.exception.ConcurrentTemplateChangeException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.exception.TemplateContentException;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateVersionRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChecklistTemplateService {

    private static final Logger log = LoggerFactory.getLogger(ChecklistTemplateService.class);

    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistTemplateVersionRepository versionRepository;

    public ChecklistTemplateService(ChecklistTemplateRepository templateRepository,
                                    ChecklistTemplateVersionRepository versionRepository) {
        this.templateRepository = templateRepository;
        this.versionRepository = versionRepository;
    }

    @Transactional(readOnly = true)
    public Page<ChecklistTemplateDTO> findAll(Pageable pageable) {
        log.debug("Finding all templates with pagination: {}", pageable);
        return templateRepository.findAll(pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public List<ChecklistTemplateDTO> findActive() {
        return templateRepository.findByActiveTrue()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChecklistTemplateDTO findById(Long id) {
        log.debug("Finding template by id: {}", id);
        ChecklistTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistTemplate", id));
        return toDTO(template);
    }

    public ChecklistTemplateDTO create(ChecklistTemplateCreateDTO createDTO) {
        log.debug("Creating template with code: {}", createDTO.getCode());

        if (templateRepository.existsByCode(createDTO.getCode())) {
            throw new DuplicateCodeException("Template", createDTO.getCode());
        }
        normalize(createDTO);
        validateContent(createDTO);

        ChecklistTemplate template = new ChecklistTemplate();
        applyData(template, createDTO);
        template.setActive(true);

        ChecklistTemplateVersion version = buildVersion(createDTO, 1);
        template.addVersion(version);
        template = templateRepository.save(template);

        ChecklistTemplateDTO dto = toDTO(template);
        dto.setCurrentVersionNumber(1);
        dto.setCurrentVersionDate(version.getPublicationDate());
        log.info("Template created with id: {}, initial version 1", template.getId());
        return dto;
    }

    public boolean update(Long id, ChecklistTemplateCreateDTO updateDTO) {
        log.debug("Updating template: {}", id);

        ChecklistTemplate template = findTemplate(id);
        ChecklistTemplateVersion activeVersion = findActiveVersion(template);

        Long activeVersionId = activeVersion == null ? null : activeVersion.getId();
        if (!Objects.equals(activeVersionId, updateDTO.getBaseVersionId())) {
            throw new ConcurrentTemplateChangeException();
        }
        if (!template.getCode().equals(updateDTO.getCode())
                && templateRepository.existsByCode(updateDTO.getCode())) {
            throw new DuplicateCodeException("Template", updateDTO.getCode());
        }
        normalize(updateDTO);
        validateContent(updateDTO);

        if (signature(toContent(template, activeVersion)).equals(signature(updateDTO))) {
            return false;
        }

        applyData(template, updateDTO);
        template.setUpdatedAt(LocalDateTime.now());

        Integer nextVersionNumber = versionRepository
                .findTopByTemplateIdOrderByVersionNumberDesc(id)
                .map(v -> v.getVersionNumber() + 1)
                .orElse(1);

        template.getVersions().forEach(v -> v.setActiveVersion(false));
        template.addVersion(buildVersion(updateDTO, nextVersionNumber));

        templateRepository.save(template);
        log.info("Template {} updated, version {} created", id, nextVersionNumber);
        return true;
    }

    @Transactional(readOnly = true)
    public ChecklistTemplateCreateDTO findContent(Long templateId) {
        ChecklistTemplate template = findTemplate(templateId);
        return toContent(template, findActiveVersion(template));
    }

    @Transactional(readOnly = true)
    public ChecklistTemplateCreateDTO findVersionContent(Long templateId, Long versionId) {
        ChecklistTemplate template = findTemplate(templateId);
        return toContent(template, findVersion(templateId, versionId));
    }

    public void deactivate(Long id) {
        log.debug("Deactivating template: {}", id);
        ChecklistTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistTemplate", id));
        template.setActive(false);
        templateRepository.save(template);
        log.info("Template {} deactivated", id);
    }

    @Transactional(readOnly = true)
    public Page<ChecklistTemplateDTO> searchByName(String name, Pageable pageable) {
        return templateRepository
                .findByNameContainingIgnoreCase(name, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public List<ChecklistTemplateVersionDTO> findVersionsByTemplateId(Long templateId) {
        if (!templateRepository.existsById(templateId)) {
            throw new ResourceNotFoundException("ChecklistTemplate", templateId);
        }
        return versionRepository
                .findByTemplateIdOrderByVersionNumberDesc(templateId)
                .stream()
                .map(this::toVersionDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public ChecklistTemplateVersionDTO findVersionById(Long templateId, Long versionId) {
        if (!templateRepository.existsById(templateId)) {
            throw new ResourceNotFoundException("ChecklistTemplate", templateId);
        }
        ChecklistTemplateVersion version = findVersion(templateId, versionId);
        return toVersionDTO(version);
    }

    private ChecklistTemplate findTemplate(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistTemplate", id));
    }

    private ChecklistTemplateVersion findActiveVersion(ChecklistTemplate template) {
        return template.getVersions().stream()
                .filter(ChecklistTemplateVersion::getActiveVersion)
                .findFirst()
                .orElse(null);
    }

    private ChecklistTemplateVersion findVersion(Long templateId, Long versionId) {
        ChecklistTemplateVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistTemplateVersion", versionId));
        if (!version.getTemplate().getId().equals(templateId)) {
            throw new ResourceNotFoundException("ChecklistTemplateVersion", versionId);
        }
        return version;
    }

    private void applyData(ChecklistTemplate template, ChecklistTemplateCreateDTO dto) {
        template.setCode(dto.getCode());
        template.setName(dto.getName());
        template.setDescription(dto.getDescription());
    }

    private ChecklistTemplateVersion buildVersion(ChecklistTemplateCreateDTO dto, Integer versionNumber) {
        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setVersionNumber(versionNumber);
        version.setActiveVersion(true);
        version.setStatus(ChecklistExecutionStatus.CREADA);
        version.setPublicationDate(LocalDate.now());

        int headerOrder = 1;
        for (ChecklistTemplateHeaderCreateDTO headerDTO : dto.getHeaders()) {
            ChecklistTemplateHeader header = new ChecklistTemplateHeader();
            header.setCode(headerDTO.getCode());
            header.setLabel(headerDTO.getLabel());
            header.setHeaderOrder(headerOrder++);
            header.setHeaderType(ChecklistHeaderType.valueOf(headerDTO.getHeaderType()));
            header.setOptions(headerDTO.getOptions());
            header.setRequired(headerDTO.getRequired());
            version.addHeader(header);
        }

        int phaseOrder = 1;
        for (ChecklistPhaseCreateDTO phaseDTO : dto.getPhases()) {
            ChecklistPhase phase = new ChecklistPhase();
            phase.setCode(phaseDTO.getCode());
            phase.setPhaseOrder(phaseOrder++);
            phase.setName(phaseDTO.getName());
            phase.setDescription(phaseDTO.getDescription());

            int itemOrder = 1;
            for (ChecklistTemplateItemCreateDTO itemDTO : phaseDTO.getItems()) {
                ChecklistItem item = new ChecklistItem();
                item.setCode(itemDTO.getCode());
                item.setItemOrder(itemOrder++);
                item.setDescription(itemDTO.getDescription());
                item.setItemType(ItemType.valueOf(itemDTO.getItemType()));
                item.setRequired(itemDTO.getRequired());
                item.setOptions(itemDTO.getOptions());
                phase.addItem(item);
            }
            version.addPhase(phase);
        }
        return version;
    }

    private ChecklistTemplateCreateDTO toContent(ChecklistTemplate template, ChecklistTemplateVersion version) {
        ChecklistTemplateCreateDTO dto = new ChecklistTemplateCreateDTO();
        dto.setCode(template.getCode());
        dto.setName(template.getName());
        dto.setDescription(template.getDescription());
        if (version == null) {
            return dto;
        }
        dto.setBaseVersionId(version.getId());

        for (ChecklistTemplateHeader header : version.getHeaders()) {
            ChecklistTemplateHeaderCreateDTO headerDTO = new ChecklistTemplateHeaderCreateDTO();
            headerDTO.setCode(header.getCode());
            headerDTO.setLabel(header.getLabel());
            headerDTO.setHeaderType(header.getHeaderType().name());
            headerDTO.setOptions(header.getOptions());
            headerDTO.setRequired(header.getRequired());
            dto.getHeaders().add(headerDTO);
        }

        for (ChecklistPhase phase : version.getPhases()) {
            ChecklistPhaseCreateDTO phaseDTO = new ChecklistPhaseCreateDTO();
            phaseDTO.setCode(phase.getCode());
            phaseDTO.setName(phase.getName());
            phaseDTO.setDescription(phase.getDescription());
            for (ChecklistItem item : phase.getItems()) {
                ChecklistTemplateItemCreateDTO itemDTO = new ChecklistTemplateItemCreateDTO();
                itemDTO.setCode(item.getCode());
                itemDTO.setDescription(item.getDescription());
                itemDTO.setItemType(item.getItemType().name());
                itemDTO.setOptions(item.getOptions());
                itemDTO.setRequired(item.getRequired());
                phaseDTO.getItems().add(itemDTO);
            }
            dto.getPhases().add(phaseDTO);
        }
        normalize(dto);
        return dto;
    }

    private void normalize(ChecklistTemplateCreateDTO dto) {
        dto.setDescription(cleanText(dto.getDescription()));
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            boolean select = ChecklistHeaderType.SELECT.name().equals(header.getHeaderType());
            header.setOptions(select ? cleanText(header.getOptions()) : null);
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            phase.setDescription(cleanText(phase.getDescription()));
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
                if (ItemType.YES_NO_NA.name().equals(item.getItemType())) {
                    item.setOptions(null);
                } else if (ItemType.SELECT.name().equals(item.getItemType()) && item.getOptions() != null) {
                    item.setOptions(splitOptions(item.getOptions()).stream().collect(Collectors.joining("-")));
                } else {
                    item.setOptions(cleanText(item.getOptions()));
                }
            }
        }
    }

    private String cleanText(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.replace("\r\n", "\n");
    }

    private List<String> splitOptions(String options) {
        return Arrays.stream(options.split("-", -1))
                .map(String::trim)
                .toList();
    }

    private void validateContent(ChecklistTemplateCreateDTO dto) {
        Map<String, String> errors = new LinkedHashMap<>();
        Set<String> headerCodes = new HashSet<>();
        for (int h = 0; h < dto.getHeaders().size(); h++) {
            ChecklistTemplateHeaderCreateDTO header = dto.getHeaders().get(h);
            if (!headerCodes.add(header.getCode())) {
                errors.put("headers[" + h + "].code",
                        new DuplicateCodeException("Header", header.getCode()).getMessage());
            }
        }

        Set<String> phaseCodes = new HashSet<>();
        for (int p = 0; p < dto.getPhases().size(); p++) {
            ChecklistPhaseCreateDTO phase = dto.getPhases().get(p);
            if (!phaseCodes.add(phase.getCode())) {
                errors.put("phases[" + p + "].code",
                        new DuplicateCodeException("Phase", phase.getCode()).getMessage());
            }
            Set<String> itemCodes = new HashSet<>();
            for (int i = 0; i < phase.getItems().size(); i++) {
                ChecklistTemplateItemCreateDTO item = phase.getItems().get(i);
                String prefix = "phases[" + p + "].items[" + i + "].";
                if (!itemCodes.add(item.getCode())) {
                    errors.put(prefix + "code", new DuplicateCodeException("Item", item.getCode()).getMessage());
                }
                if (ItemType.SELECT.name().equals(item.getItemType()) && !hasValidOptions(item.getOptions())) {
                    errors.put(prefix + "options",
                            "Escriba al menos dos opciones distintas separadas por guiones, sin dejar ninguna vac\u00eda");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new TemplateContentException(errors);
        }
    }

    private boolean hasValidOptions(String options) {
        if (options == null) {
            return false;
        }
        List<String> values = splitOptions(options);
        return values.size() >= 2
                && values.stream().noneMatch(String::isEmpty)
                && new HashSet<>(values).size() == values.size();
    }

    private List<Object> signature(ChecklistTemplateCreateDTO dto) {
        List<Object> signature = new ArrayList<>();
        signature.add(Arrays.asList(dto.getCode(), dto.getName(), dto.getDescription()));
        for (ChecklistTemplateHeaderCreateDTO header : dto.getHeaders()) {
            signature.add(Arrays.asList("header", header.getCode(), header.getLabel(), header.getHeaderType(),
                    header.getOptions(), header.getRequired()));
        }
        for (ChecklistPhaseCreateDTO phase : dto.getPhases()) {
            signature.add(Arrays.asList("phase", phase.getCode(), phase.getName(), phase.getDescription()));
            for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
                signature.add(Arrays.asList("item", item.getCode(), item.getDescription(), item.getItemType(),
                        item.getOptions(), item.getRequired()));
            }
        }
        return signature;
    }

    private ChecklistTemplateDTO toDTO(ChecklistTemplate template) {
        ChecklistTemplateDTO dto = new ChecklistTemplateDTO();
        dto.setId(template.getId());
        dto.setCode(template.getCode());
        dto.setName(template.getName());
        dto.setDescription(template.getDescription());
        dto.setActive(template.getActive());
        dto.setCreatedAt(template.getCreatedAt());
        dto.setUpdatedAt(template.getUpdatedAt());

        template.getVersions().stream()
                .filter(ChecklistTemplateVersion::getActiveVersion)
                .findFirst()
                .ifPresent(v -> {
                    dto.setCurrentVersionId(v.getId());
                    dto.setCurrentVersionNumber(v.getVersionNumber());
                    dto.setCurrentVersionDate(v.getPublicationDate());
                });

        return dto;
    }

    private ChecklistTemplateVersionDTO toVersionDTO(ChecklistTemplateVersion version) {
        ChecklistTemplateVersionDTO dto = new ChecklistTemplateVersionDTO();
        dto.setId(version.getId());
        dto.setTemplateId(version.getTemplate().getId());
        dto.setTemplateCode(version.getTemplate().getCode());
        dto.setTemplateName(version.getTemplate().getName());
        dto.setVersionNumber(version.getVersionNumber());
        dto.setActiveVersion(version.getActiveVersion());
        dto.setStatus(version.getStatus().name());
        dto.setPublicationDate(version.getPublicationDate());
        dto.setEffectiveDate(version.getEffectiveDate());
        dto.setCreatedAt(version.getCreatedAt());
        dto.setUpdatedAt(version.getUpdatedAt());
        return dto;
    }
}
