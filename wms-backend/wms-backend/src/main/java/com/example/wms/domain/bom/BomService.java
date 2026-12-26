package com.example.wms.domain.bom;

import com.example.wms.domain.item.*;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BomService {
    private final BomRepository bomRepository;
    private final ItemRepository itemRepository;
    private final ItemService itemService;

    @Transactional(readOnly = true)
    public List<BomDto.Response> list() {
        return bomRepository.findAll().stream()
                .sorted(Comparator.comparing((Bom b) -> b.getParent().getCode()).thenComparing(Bom::getVersion))
                .map(BomDto.Response::from).toList();
    }

    /** 저장할 때마다 새 버전을 만들고 그 버전만 사용중 */
    public BomDto.Response save(BomDto.Save req) {
        Item parent = itemService.lock(req.parentCode());
        if (parent.getKind() == ItemKind.MATERIAL) throw new BusinessException("자재는 상위 품목이 될 수 없습니다");
        Bom bom = new Bom(parent, bomRepository.countByParent(parent) + 1);
        var seen = new HashSet<String>();
        for (var line : req.lines()) {
            Item child = itemRepository.findByCode(line.childCode()).filter(i -> !i.isDeleted())
                    .orElseThrow(() -> new BusinessException("품목이 없습니다: " + line.childCode()));
            if (child.getKind() == ItemKind.FINISHED) throw new BusinessException("완제품은 하위 품목이 될 수 없습니다");
            if (!seen.add(child.getCode())) throw new BusinessException("하위 품목이 중복되었습니다");
            bom.addLine(child, line.qty());
        }
        checkCycle(bom);
        deactivateOthers(parent);
        return BomDto.Response.from(bomRepository.save(bom));
    }

    public void activate(Long id) {
        Bom bom = find(id);
        if (bom.getParent().isDeleted() || bom.getLines().stream().anyMatch(l -> l.getChild().isDeleted())) {
            throw new BusinessException("삭제된 품목이 포함된 BOM입니다");
        }
        checkCycle(bom);
        deactivateOthers(bom.getParent());
        bom.activate();
    }

    public void deactivate(Long id) { find(id).deactivate(); }

    /** 다단계 구성 (사용중 BOM 기준) */
    @Transactional(readOnly = true)
    public BomDto.Tree tree(String code) {
        Item item = itemRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException("품목이 없습니다"));
        return tree(item, BigDecimal.ONE, activeByParentId());
    }

    public Map<Long, Bom> activeByParentId() {
        return bomRepository.findByActiveTrue().stream()
                .collect(Collectors.toMap(b -> b.getParent().getId(), b -> b));
    }

    private BomDto.Tree tree(Item item, BigDecimal qty, Map<Long, Bom> boms) {
        Bom bom = boms.get(item.getId());
        List<BomDto.Tree> children = bom == null ? List.of()
                : bom.getLines().stream().map(l -> tree(l.getChild(), l.getQty(), boms)).toList();
        return new BomDto.Tree(item.getCode(), item.getName(), qty, children);
    }

    private void checkCycle(Bom bom) {
        var boms = activeByParentId();
        Long target = bom.getParent().getId();
        if (bom.getLines().stream().anyMatch(l -> uses(l.getChild().getId(), target, boms))) {
            throw new BusinessException("순환 구조가 되어 사용할 수 없습니다");
        }
    }

    private boolean uses(Long from, Long target, Map<Long, Bom> boms) {
        if (from.equals(target)) return true;
        Bom bom = boms.get(from);
        return bom != null && bom.getLines().stream().anyMatch(l -> uses(l.getChild().getId(), target, boms));
    }

    private void deactivateOthers(Item parent) {
        bomRepository.findByParent(parent).forEach(Bom::deactivate);
    }

    private Bom find(Long id) {
        return bomRepository.findById(id).orElseThrow(() -> new BusinessException("BOM이 없습니다"));
    }
}
