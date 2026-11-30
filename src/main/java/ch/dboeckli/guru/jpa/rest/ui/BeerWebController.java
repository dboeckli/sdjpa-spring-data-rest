package ch.dboeckli.guru.jpa.rest.ui;

import ch.dboeckli.guru.jpa.rest.domain.Beer;
import ch.dboeckli.guru.jpa.rest.domain.BeerStyleEnum;
import ch.dboeckli.guru.jpa.rest.repository.BeerRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

@Controller
@RequestMapping(BeerWebController.WEB_BASE_PATH)
@RequiredArgsConstructor
@Slf4j
public class BeerWebController {

    public static final String WEB_BASE_PATH = "/web";

    public static final String BEERS_TEMPLATE = "beers";

    public static final String BEER_TEMPLATE = "beer";

    public static final String BEER_FORM_TEMPLATE = "beerForm";

    public static final String LIST_BEERS_PAGE = WEB_BASE_PATH + "/" + BEERS_TEMPLATE;

    public static final String BEER_PAGE = WEB_BASE_PATH + "/" + BEER_TEMPLATE;

    public static final String REDIRECT_PREFIX = "redirect:";

    private final BeerRepository beerRepository;

    @GetMapping("/" + BEERS_TEMPLATE)
    public String listBeers(Model model, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        Page<Beer> beerPage = beerRepository.findAll(PageRequest.of(page, size));
        model.addAttribute(BEERS_TEMPLATE, beerPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", beerPage.getTotalPages());
        model.addAttribute("totalItems", beerPage.getTotalElements());

        int totalPages = beerPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages).boxed().toList();
            model.addAttribute("pageNumbers", pageNumbers);
        }

        // Calculate start and end page numbers for pagination
        int paginationSize = 5; // Number of page links to show
        int startPage = Math.max(0, page - paginationSize / 2);
        int endPage = Math.min(totalPages - 1, startPage + paginationSize - 1);

        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);

        return BEERS_TEMPLATE;
    }

    @GetMapping("/" + BEER_TEMPLATE + "/{id}")
    public String getBeer(@PathVariable UUID id, Model model) {
        Beer beer = beerRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("beer", beer);
        return BEER_TEMPLATE;
    }

    @GetMapping("/" + BEER_TEMPLATE + "/new")
    public String newBeerForm(Model model) {
        log.info("Creating new beer in form");
        model.addAttribute("beer", new BeerForm());
        return BEER_FORM_TEMPLATE;
    }

    @PostMapping("/" + BEER_TEMPLATE + "/save-new-beer/")
    public String createBeer(@Valid @ModelAttribute("beer") BeerForm beerForm, BindingResult bindingResult,
            Model model) {
        log.info("### Creating new beer: {}", beerForm);
        if (bindingResult.hasErrors()) {
            log.warn("Validation errors occurred: {}", bindingResult.getAllErrors());
            model.addAttribute("beer", beerForm);
            return BEER_FORM_TEMPLATE;
        }
        Beer newBeer = Beer.builder()
            .beerName(beerForm.getBeerName())
            .beerStyle(beerForm.getBeerStyle())
            .upc(beerForm.getUpc())
            .quantityOnHand(beerForm.getQuantityOnHand())
            .price(beerForm.getPrice())
            .createdDate(Timestamp.valueOf(LocalDateTime.now(ZoneId.systemDefault())))
            .lastModifiedDate(Timestamp.valueOf(LocalDateTime.now(ZoneId.systemDefault())))
            .build();
        Beer createdBeer = beerRepository.save(newBeer);
        log.info("### Created new beer: {}", createdBeer);
        return REDIRECT_PREFIX + LIST_BEERS_PAGE;
    }

    @GetMapping("/" + BEER_TEMPLATE + "/edit/{id}")
    public String editBeerForm(@PathVariable UUID id, Model model) {
        log.info("Updating existing beer in form");
        Beer beer = beerRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Beer not found"));
        model.addAttribute("beer", toBeerForm(beer));
        return BEER_FORM_TEMPLATE;
    }

    @PostMapping("/" + BEER_TEMPLATE + "/edit/{id}")
    public String updateBeer(@PathVariable UUID id, @Valid @ModelAttribute("beer") BeerForm beerForm) {
        log.info("### Updating beer: {}", id);
        Beer existingBeer = beerRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Beer not found"));

        // Update the fields of the existing beer
        existingBeer.setBeerName(beerForm.getBeerName());
        existingBeer.setBeerStyle(beerForm.getBeerStyle());
        existingBeer.setUpc(beerForm.getUpc());
        existingBeer.setQuantityOnHand(beerForm.getQuantityOnHand());
        existingBeer.setPrice(beerForm.getPrice());

        beerRepository.save(existingBeer);
        log.info("### Updating beer: {} to {}", existingBeer, beerForm);
        return REDIRECT_PREFIX + LIST_BEERS_PAGE;
    }

    private BeerForm toBeerForm(Beer beer) {
        return BeerForm.builder()
            .id(beer.getId())
            .beerName(beer.getBeerName())
            .beerStyle(beer.getBeerStyle())
            .upc(beer.getUpc())
            .quantityOnHand(beer.getQuantityOnHand())
            .price(beer.getPrice())
            .build();
    }

    @PostMapping(BEER_TEMPLATE + "/delete/{id}")
    public String deleteBeer(@PathVariable UUID id) {
        log.info("Deleting beer with ID: {}", id);
        beerRepository.deleteById(id);
        log.info("Deleted beer with ID: {}", id);
        return REDIRECT_PREFIX + LIST_BEERS_PAGE;
    }

    @GetMapping("/" + BEERS_TEMPLATE + "/search")
    public String searchBeers(Model model, @RequestParam(required = false) String beerName,
            @RequestParam(required = false) BeerStyleEnum beerStyle, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        Page<Beer> beerPage;

        if (beerName != null && !beerName.isEmpty() && beerStyle != null) {
            beerPage = beerRepository.findAllByBeerNameAndBeerStyle(beerName, beerStyle, PageRequest.of(page, size));
        }
        else if (beerName != null && !beerName.isEmpty()) {
            beerPage = beerRepository.findAllByBeerName(beerName, PageRequest.of(page, size));
        }
        else if (beerStyle != null) {
            beerPage = beerRepository.findAllByBeerStyle(beerStyle, PageRequest.of(page, size));
        }
        else {
            beerPage = beerRepository.findAll(PageRequest.of(page, size));
        }

        model.addAttribute(BEERS_TEMPLATE, beerPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", beerPage.getTotalPages());
        model.addAttribute("totalItems", beerPage.getTotalElements());
        model.addAttribute("beerName", beerName);
        model.addAttribute("beerStyle", beerStyle);

        int totalPages = beerPage.getTotalPages();
        if (totalPages > 0) {
            List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages).boxed().toList();
            model.addAttribute("pageNumbers", pageNumbers);
        }

        // Calculate start and end page numbers for pagination
        int paginationSize = 5; // Number of page links to show
        int startPage = Math.max(0, page - paginationSize / 2);
        int endPage = Math.min(totalPages - 1, startPage + paginationSize - 1);

        model.addAttribute("startPage", startPage);
        model.addAttribute("endPage", endPage);

        return BEERS_TEMPLATE;
    }

    @GetMapping("/" + BEER_TEMPLATE + "/search/upc")
    public String findBeerByUpc(@RequestParam String upc, Model model) {
        Beer beer = beerRepository.findByUpc(upc);
        if (beer != null) {
            model.addAttribute("beer", beer);
            return BEER_TEMPLATE;
        }
        else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Beer not found with UPC: " + upc);
        }
    }

}
