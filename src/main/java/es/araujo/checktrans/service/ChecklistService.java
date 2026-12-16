package es.araujo.checktrans.service;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.exception.TemplateContentException;
import es.araujo.checktrans.dto.EditableContent;
import es.araujo.checktrans.dto.ChecklistImportDTO;
import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistHeaderValue;
import es.araujo.checktrans.domain.ChecklistItem;
import es.araujo.checktrans.domain.ChecklistListPhase;
import es.araujo.checktrans.domain.ChecklistVersion;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateHeader;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistHeaderValueDTO;
import es.araujo.checktrans.dto.ChecklistItemDTO;
import es.araujo.checktrans.dto.PhaseGroupDTO;
import es.araujo.checktrans.exception.ChecklistInUseException;
import es.araujo.checktrans.exception.DuplicateCodeException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistExecutionRepository;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateRepository;
import es.araujo.checktrans.repository.template.ChecklistTemplateVersionRepository;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ChecklistVersionDTO;
import es.araujo.checktrans.dto.ChecklistViewDTO;
import es.araujo.checktrans.dto.ContentViewDTO;
import es.araujo.checktrans.repository.SearchText;
import es.araujo.checktrans.exception.ConcurrentChecklistChangeException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChecklistService {

    private static final Logger log = LoggerFactory.getLogger(ChecklistService.class);

    private final ChecklistRepository checklistRepository;
    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistTemplateVersionRepository versionRepository;
    private final ChecklistExecutionRepository executionRepository;
    private final AuthorNames authorNames;

    public ChecklistService(ChecklistRepository checklistRepository,
                            ChecklistTemplateRepository templateRepository,
                            ChecklistTemplateVersionRepository versionRepository,
                            ChecklistExecutionRepository executionRepository,
                            AuthorNames authorNames) {
        this.checklistRepository = checklistRepository;
        this.templateRepository = templateRepository;
        this.versionRepository = versionRepository;
        this.executionRepository = executionRepository;
        this.authorNames = authorNames;
    }

    @Transactional(readOnly = true)
    public Page<ChecklistDTO> findAll(Pageable pageable) {
        log.debug("Finding all checklists with pagination: {}", pageable);
        return checklistRepository.findAll(pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ChecklistDTO findById(Long id) {
        log.debug("Finding checklist by id: {}", id);
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", id));
        return toDTO(checklist);
    }

    public ChecklistDTO create(ChecklistCreateDTO createDTO) {
        log.debug("Creating checklist with code: {}", createDTO.getCode());

        if (checklistRepository.existsByCode(createDTO.getCode())) {
            throw new DuplicateCodeException("Checklist", createDTO.getCode());
        }

        Checklist checklist = new Checklist();
        checklist.setCode(createDTO.getCode());
        checklist.setName(createDTO.getName());

        if (createDTO.getTemplateId() != null) {
            ChecklistVersion version = new ChecklistVersion();
            version.setVersionNumber(1);
            checklist.addVersion(version);

            ChecklistTemplate template = templateRepository.findById(createDTO.getTemplateId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plantilla", createDTO.getTemplateId()));
            checklist.setTemplateId(template.getId());
            checklist.setTemplateName(template.getName());
            if (createDTO.getName() == null || createDTO.getName().isBlank()) {
                checklist.setName(template.getName());
            }

            ChecklistTemplateVersion activeVersion = versionRepository
                    .findFirstByTemplateIdAndActiveVersionTrue(template.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Versi\u00f3n activa no encontrada"));

            checklist.setTemplateVersionNumber(activeVersion.getVersionNumber());
            version.setColor(activeVersion.getColor());
            version.setIcon(activeVersion.getIcon());
            activeVersion.getPhases().forEach(phase -> version.addPhase(copyPhase(phase)));

            for (ChecklistTemplateHeader header : activeVersion.getHeaders()) {
                ChecklistHeaderValue headerValue = new ChecklistHeaderValue();
                headerValue.setHeaderId(header.getId());
                headerValue.setHeaderCode(header.getCode());
                headerValue.setHeaderLabel(header.getLabel());
                headerValue.setHeaderType(header.getHeaderType().name());
                headerValue.setHeaderOrder(header.getHeaderOrder());
                headerValue.setRequired(header.getRequired());
                headerValue.setOptions(header.getOptions());
                version.addHeaderValue(headerValue);
            }
        }

        Checklist saved = checklistRepository.save(checklist);
        log.info("Checklist created with id: {}", saved.getId());
        return toDTO(saved);
    }

    public ChecklistDTO createFromImport(ChecklistImportDTO importDTO) {
        String templateCode = ContentRules.cleanText(importDTO.getTemplateCode());
        if (templateCode != null) {
            return createFromTemplateCode(importDTO, templateCode);
        }
        Checklist saved = checklistRepository.save(buildImported(importDTO));
        log.info("Checklist created with id: {} from imported content", saved.getId());
        return toDTO(saved);
    }

    public ChecklistDTO createFromTemplateContent(ChecklistImportDTO importDTO, Long originVersionId) {
        ChecklistTemplateVersion origin = versionRepository.findById(originVersionId)
                .filter(version -> Boolean.TRUE.equals(version.getTemplate().getActive()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "La plantilla de la que part\u00eda ya no est\u00e1 disponible"));
        Checklist checklist = buildImported(importDTO);
        checklist.setTemplateId(origin.getTemplate().getId());
        checklist.setTemplateName(origin.getTemplate().getName());
        checklist.setTemplateVersionNumber(origin.getVersionNumber());

        Map<String, Long> headerIds = new HashMap<>();
        origin.getHeaders().forEach(header -> headerIds.put(header.getCode(), header.getId()));
        checklist.getCurrentVersion().ifPresent(version -> version.getHeaderValues()
                .forEach(header -> header.setHeaderId(headerIds.get(header.getHeaderCode()))));

        Checklist saved = checklistRepository.save(checklist);
        log.info("Checklist created with id: {} from template content", saved.getId());
        return toDTO(saved);
    }

    private Checklist buildImported(ChecklistImportDTO importDTO) {
        if (checklistRepository.existsByCode(importDTO.getCode())) {
            throw new DuplicateCodeException("Checklist", importDTO.getCode());
        }
        if (ContentRules.cleanText(importDTO.getName()) == null) {
            throw new TemplateContentException(Map.of("name", "El nombre es obligatorio"));
        }
        ContentRules.normalize(importDTO);
        ContentRules.validate(importDTO);

        Checklist checklist = new Checklist();
        checklist.setCode(importDTO.getCode());
        checklist.setName(importDTO.getName());
        checklist.addVersion(buildVersion(importDTO, 1, null));
        return checklist;
    }

    private ChecklistDTO createFromTemplateCode(ChecklistImportDTO importDTO, String templateCode) {
        if (!importDTO.getHeaders().isEmpty() || !importDTO.getPhases().isEmpty()
                || ContentRules.cleanText(importDTO.getColor()) != null
                || ContentRules.cleanText(importDTO.getIcon()) != null) {
            throw new TemplateContentException(Map.of("templateCode",
                    "Indique templateCode o el contenido de la lista, no las dos cosas"));
        }
        ChecklistTemplate template = templateRepository.findByCode(templateCode)
                .filter(found -> Boolean.TRUE.equals(found.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No hay ninguna plantilla activa con el c\u00f3digo '" + templateCode + "'"));
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode(importDTO.getCode());
        createDTO.setName(importDTO.getName());
        createDTO.setTemplateId(template.getId());
        return create(createDTO);
    }

    private ChecklistListPhase copyPhase(es.araujo.checktrans.domain.template.ChecklistPhase templatePhase) {
        ChecklistListPhase phase = new ChecklistListPhase();
        phase.setCode(templatePhase.getCode());
        phase.setName(templatePhase.getName());
        phase.setDescription(templatePhase.getDescription());
        phase.setColor(templatePhase.getColor());
        phase.setIcon(templatePhase.getIcon());
        phase.setPhaseOrder(templatePhase.getPhaseOrder());
        phase.setElements(new ArrayList<>(templatePhase.getElements()));
        for (es.araujo.checktrans.domain.template.ChecklistItem templateItem : templatePhase.getItems()) {
            ChecklistItem item = new ChecklistItem();
            item.setCode(templateItem.getCode());
            item.setDescription(templateItem.getDescription());
            item.setItemType(templateItem.getItemType().name());
            item.setOptions(templateItem.getOptions());
            item.setRequired(templateItem.getRequired());
            item.setItemOrder(templateItem.getItemOrder());
            phase.addItem(item);
        }
        return phase;
    }

    @Transactional(readOnly = true)
    public ChecklistEditDTO findContent(Long id) {
        Checklist checklist = findChecklist(id);
        return toContent(checklist, checklist.getCurrentVersion().orElse(null));
    }

    @Transactional(readOnly = true)
    public ChecklistEditDTO findVersionContent(Long id, Integer versionNumber) {
        Checklist checklist = findChecklist(id);
        ChecklistVersion version = checklist.getVersions().stream()
                .filter(v -> v.getVersionNumber().equals(versionNumber))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("ChecklistVersion", Long.valueOf(versionNumber)));
        return toContent(checklist, version);
    }

    @Transactional(readOnly = true)
    public List<ChecklistVersionDTO> findVersions(Long id) {
        return findChecklist(id).getVersions().stream()
                .sorted(Comparator.comparing(ChecklistVersion::getVersionNumber).reversed())
                .map(this::toVersionDTO)
                .toList();
    }

    public boolean update(Long id, ChecklistEditDTO editDTO) {
        log.debug("Updating checklist: {}", id);
        Checklist checklist = findChecklist(id);
        ChecklistVersion current = checklist.getCurrentVersion().orElse(null);

        Long currentId = current == null ? null : current.getId();
        if (!Objects.equals(currentId, editDTO.getBaseVersionId())) {
            throw new ConcurrentChecklistChangeException();
        }
        if (!checklist.getCode().equals(editDTO.getCode())
                && checklistRepository.existsByCode(editDTO.getCode())) {
            throw new DuplicateCodeException("Checklist", editDTO.getCode());
        }
        ContentRules.normalize(editDTO);
        ContentRules.validate(editDTO);

        if (signature(toContent(checklist, current)).equals(signature(editDTO))) {
            return false;
        }

        checklist.setCode(editDTO.getCode());
        checklist.setName(editDTO.getName());
        checklist.setUpdatedAt(LocalDateTime.now());
        int number = current == null ? 1 : current.getVersionNumber() + 1;
        checklist.addVersion(buildVersion(editDTO, number, current));
        checklistRepository.save(checklist);
        log.info("Checklist {} updated, version {} created", id, number);
        return true;
    }

    private Checklist findChecklist(Long id) {
        return checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Checklist", id));
    }

    private ChecklistVersion buildVersion(EditableContent dto, int number, ChecklistVersion previous) {
        Map<String, Long> templateHeaderIds = new HashMap<>();
        if (previous != null) {
            previous.getHeaderValues().stream()
                    .filter(header -> header.getHeaderId() != null)
                    .forEach(header -> templateHeaderIds.put(header.getHeaderCode(), header.getHeaderId()));
        }

        ChecklistVersion version = new ChecklistVersion();
        version.setVersionNumber(number);
        version.setColor(dto.getColor());
        version.setIcon(dto.getIcon());

        int headerOrder = 1;
        for (ChecklistTemplateHeaderCreateDTO headerDTO : dto.getHeaders()) {
            ChecklistHeaderValue header = new ChecklistHeaderValue();
            header.setHeaderId(templateHeaderIds.get(headerDTO.getCode()));
            header.setHeaderCode(headerDTO.getCode());
            header.setHeaderLabel(headerDTO.getLabel());
            header.setHeaderType(headerDTO.getHeaderType());
            header.setHeaderOrder(headerOrder++);
            header.setRequired(headerDTO.getRequired());
            header.setOptions(headerDTO.getOptions());
            version.addHeaderValue(header);
        }

        int phaseOrder = 1;
        for (ChecklistPhaseCreateDTO phaseDTO : dto.getPhases()) {
            ChecklistListPhase phase = new ChecklistListPhase();
            phase.setCode(phaseDTO.getCode());
            phase.setName(phaseDTO.getName());
            phase.setDescription(phaseDTO.getDescription());
            phase.setColor(phaseDTO.getColor());
            phase.setIcon(phaseDTO.getIcon());
            phase.setElements(ContentRules.toDefinitions(phaseDTO.getElements()));
            phase.setPhaseOrder(phaseOrder++);
            int itemOrder = 1;
            for (ChecklistTemplateItemCreateDTO itemDTO : phaseDTO.getItems()) {
                ChecklistItem item = new ChecklistItem();
                item.setCode(itemDTO.getCode());
                item.setDescription(itemDTO.getDescription());
                item.setItemType(itemDTO.getItemType());
                item.setOptions(itemDTO.getOptions());
                item.setRequired(itemDTO.getRequired());
                item.setItemOrder(itemOrder++);
                phase.addItem(item);
            }
            version.addPhase(phase);
        }
        return version;
    }

    private ChecklistEditDTO toContent(Checklist checklist, ChecklistVersion version) {
        ChecklistEditDTO dto = new ChecklistEditDTO();
        dto.setCode(checklist.getCode());
        dto.setName(checklist.getName());
        if (version == null) {
            return dto;
        }
        dto.setBaseVersionId(version.getId());
        dto.setColor(version.getColor());
        dto.setIcon(version.getIcon());

        for (ChecklistHeaderValue header : version.getHeaderValues()) {
            ChecklistTemplateHeaderCreateDTO headerDTO = new ChecklistTemplateHeaderCreateDTO();
            headerDTO.setCode(header.getHeaderCode());
            headerDTO.setLabel(header.getHeaderLabel());
            headerDTO.setHeaderType(header.getHeaderType());
            headerDTO.setOptions(header.getOptions());
            headerDTO.setRequired(Boolean.TRUE.equals(header.getRequired()));
            dto.getHeaders().add(headerDTO);
        }

        for (ChecklistListPhase phase : version.getPhases()) {
            ChecklistPhaseCreateDTO phaseDTO = new ChecklistPhaseCreateDTO();
            phaseDTO.setCode(phase.getCode());
            phaseDTO.setName(phase.getName());
            phaseDTO.setDescription(phase.getDescription());
            phaseDTO.setColor(phase.getColor());
            phaseDTO.setIcon(phase.getIcon());
            phaseDTO.setElements(ContentRules.toElementDTOs(phase.getElements()));
            for (ChecklistItem item : phase.getItems()) {
                ChecklistTemplateItemCreateDTO itemDTO = new ChecklistTemplateItemCreateDTO();
                itemDTO.setCode(item.getCode());
                itemDTO.setDescription(item.getDescription());
                itemDTO.setItemType(item.getItemType());
                itemDTO.setOptions(item.getOptions());
                itemDTO.setRequired(Boolean.TRUE.equals(item.getRequired()));
                phaseDTO.getItems().add(itemDTO);
            }
            dto.getPhases().add(phaseDTO);
        }
        ContentRules.normalize(dto);
        return dto;
    }

    private List<Object> signature(ChecklistEditDTO dto) {
        List<Object> signature = new ArrayList<>();
        signature.add(Arrays.asList(dto.getCode(), dto.getName()));
        signature.addAll(ContentRules.signature(dto));
        return signature;
    }

    private ChecklistVersionDTO toVersionDTO(ChecklistVersion version) {
        ChecklistVersionDTO dto = new ChecklistVersionDTO();
        dto.setVersionNumber(version.getVersionNumber());
        dto.setCreatedAt(version.getCreatedAt());
        dto.setCreatedByName(authorNames.of(version.getCreatedBy()));
        dto.setHeaderCount(version.getHeaderValues().size());
        dto.setPhaseCount(version.getPhases().size());
        dto.setItemCount(version.getPhases().stream().mapToInt(phase -> phase.getItems().size()).sum());
        return dto;
    }

    public void delete(Long id) {
        log.debug("Deleting checklist: {}", id);
        if (!checklistRepository.existsById(id)) {
            throw new ResourceNotFoundException("Checklist", id);
        }
        if (executionRepository.existsByChecklistId(id)) {
            throw new ChecklistInUseException();
        }
        checklistRepository.deleteById(id);
        log.info("Checklist deleted: {}", id);
    }

    @Transactional(readOnly = true)
    public Page<ChecklistDTO> search(String text, Pageable pageable) {
        return checklistRepository
                .findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(text, text, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<ChecklistDTO> searchIgnoringAccents(String text, Pageable pageable) {
        return checklistRepository.searchByPattern(SearchText.pattern(text), pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public ChecklistViewDTO findView(Long id) {
        Checklist checklist = checklistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe ninguna lista con el id " + id));
        return ChecklistViewDTO.detail(toDTO(checklist),
                ContentViewDTO.from(toContent(checklist, checklist.getCurrentVersion().orElse(null))));
    }

    private ChecklistDTO toDTO(Checklist checklist) {
        ChecklistDTO dto = new ChecklistDTO();
        dto.setId(checklist.getId());
        dto.setCode(checklist.getCode());
        dto.setCreatedAt(checklist.getCreatedAt());
        dto.setCreatedByName(authorNames.of(checklist.getCreatedBy()));
        dto.setUpdatedByName(authorNames.of(checklist.getUpdatedBy()));
        dto.setUpdatedAt(checklist.getUpdatedAt());
        dto.setTemplateId(checklist.getTemplateId());
        dto.setTemplateName(checklist.getTemplateName());

        dto.setName(checklist.getName());
        dto.setTemplateVersionNumber(checklist.getTemplateVersionNumber());
        dto.setVersionNumber(checklist.getCurrentVersion()
                .map(ChecklistVersion::getVersionNumber)
                .orElse(null));

        checklist.getCurrentVersion().ifPresent(version -> {
            dto.setColor(version.getColor());
            dto.setIcon(version.getIcon());
        });

        List<PhaseGroupDTO> phaseDTOs = checklist.getPhases().stream()
                .map(phase -> {
                    PhaseGroupDTO group = new PhaseGroupDTO(phase.getPhaseOrder(), phase.getName(),
                            phase.getItems().stream().map(this::toItemDTO).toList(), phase.getElements());
                    group.setColor(phase.getColor());
                    group.setIcon(phase.getIcon());
                    return group;
                })
                .toList();
        dto.setPhases(phaseDTOs);
        dto.setPhaseCount(phaseDTOs.size());
        dto.setItemCount(phaseDTOs.stream().mapToInt(phase -> phase.getItems().size()).sum());

        if (checklist.getHeaderValues() != null) {
            List<ChecklistHeaderValueDTO> headerDTOs = checklist.getHeaderValues().stream()
                    .map(this::toHeaderValueDTO)
                    .toList();
            dto.setHeaderValues(headerDTOs);
            dto.setHeaderCount(headerDTOs.size());
        }

        return dto;
    }

    private ChecklistItemDTO toItemDTO(ChecklistItem item) {
        ChecklistItemDTO dto = new ChecklistItemDTO();
        dto.setId(item.getId());
        dto.setCode(item.getCode());
        dto.setDescription(item.getDescription());
        dto.setItemOrder(item.getItemOrder());
        dto.setItemType(item.getItemType());
        dto.setRequired(item.getRequired());
        dto.setOptions(item.getOptions());
        return dto;
    }

    private ChecklistHeaderValueDTO toHeaderValueDTO(ChecklistHeaderValue headerValue) {
        ChecklistHeaderValueDTO dto = new ChecklistHeaderValueDTO();
        dto.setId(headerValue.getId());
        dto.setHeaderId(headerValue.getHeaderId());
        dto.setHeaderCode(headerValue.getHeaderCode());
        dto.setHeaderLabel(headerValue.getHeaderLabel());
        dto.setHeaderType(headerValue.getHeaderType());
        dto.setHeaderOrder(headerValue.getHeaderOrder());
        dto.setRequired(headerValue.getRequired());
        dto.setOptions(headerValue.getOptions());
        return dto;
    }
}
