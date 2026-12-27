package com.example.wms.domain.item;

import com.example.wms.domain.bom.Bom;
import com.example.wms.domain.bom.BomRepository;
import com.example.wms.domain.wip.WipLotRepository;
import com.example.wms.global.error.BusinessException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ItemService {
    private final ItemRepository itemRepository;
    private final BomRepository bomRepository;
    private final WipLotRepository wipLotRepository;

    @Transactional(readOnly = true)
    public List<ItemDto.Response> list() {
        return itemRepository.findByDeletedFalseOrderByCode().stream().map(ItemDto.Response::from).toList();
    }

    /** 품목코드는 자동 생성 */
    public ItemDto.Response create(ItemDto.Create req) {
        return register(nextCode(req.kind()), req);
    }

    /** 코드를 지정해 등록 (테스트 데이터용) */
    public ItemDto.Response register(String code, ItemDto.Create req) {
        if (itemRepository.existsByCode(code)) throw new BusinessException("이미 있는 품목코드입니다");
        Item item = new Item(code, req.name().trim(), req.kind(), req.unit(), req.safetyStock());
        item.changeNote(req.note());
        return ItemDto.Response.from(itemRepository.save(item));
    }

    /** M/S/P + 4자리 중 비어 있는 가장 작은 번호 (삭제한 품목의 코드는 다시 쓰지 않는다) */
    public String nextCode(ItemKind kind) {
        String prefix = switch (kind) {
            case MATERIAL -> "M";
            case SEMI -> "S";
            case FINISHED -> "P";
        };
        int n = 1;
        while (itemRepository.existsByCode(prefix + String.format("%04d", n))) n++;
        return prefix + String.format("%04d", n);
    }

    public ItemDto.Response update(String code, ItemDto.Update req) {
        Item item = lock(code);
        if (req.kind() != item.getKind() && bomRepository.existsUsing(item.getId())) {
            throw new BusinessException("BOM에 등록된 품목은 구분을 바꿀 수 없습니다");
        }
        item.update(req.name().trim(), req.kind(), req.unit(), req.safetyStock());
        item.changeNote(req.note());
        return ItemDto.Response.from(item);
    }

    public ItemDto.Response setPack(String code, ItemDto.Pack req) {
        Item item = lock(code);
        if (req.caseQty() == 0 && bomRepository.existsCaseBasis(item.getId())) {
            throw new BusinessException("CASE 기준 BOM이 있어 케이스를 없앨 수 없습니다");
        }
        item.setPack(req.caseQty(), req.boxQty(), req.palletQty());
        return ItemDto.Response.from(item);
    }

    /** 이력 보존을 위한 논리 삭제 */
    public void delete(String code) {
        Item item = lock(code);
        if (item.getStockQty().signum() != 0 || wipLotRepository.existsByItem(item)) {
            throw new BusinessException("재고가 남아 있어 삭제할 수 없습니다");
        }
        if (bomRepository.existsActiveWithChild(item.getId())) {
            throw new BusinessException("사용 중인 BOM에 들어 있어 삭제할 수 없습니다");
        }
        bomRepository.findByParentAndActiveTrue(item).ifPresent(Bom::deactivate);
        item.delete();
    }

    /** 재고나 품목을 바꾸기 전에 반드시 이 메서드로 잠근다 */
    public Item lock(String code) {
        return itemRepository.lockByCode(code)
                .filter(i -> !i.isDeleted())
                .orElseThrow(() -> new BusinessException("품목이 없습니다: " + code));
    }
}
