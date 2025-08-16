
package com.mycompany.mavenproject2;


import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import jakarta.xml.bind.Marshaller; // Pour la persistance 

import java.io.OutputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.regex.Pattern; 
import java.util.regex.Matcher;
import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.io.FileWriter; // AJOUTÉ : Pour la persistance XML

import org.primefaces.model.diagram.DefaultDiagramModel;
import org.primefaces.model.diagram.Element;
import org.primefaces.model.diagram.Connection;
import org.primefaces.model.diagram.endpoint.DotEndPoint;
import org.primefaces.model.diagram.endpoint.EndPointAnchor;
import org.primefaces.model.diagram.connector.FlowChartConnector;
import org.primefaces.model.diagram.overlay.ArrowOverlay;
import org.primefaces.model.diagram.endpoint.EndPoint;
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.file.UploadedFile;

@Named
@ViewScoped
public class DiagramManagerBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private DefaultDiagramModel model;
    private String selectedScenario;
    private String selectedService;
    private List<String> scenarioNames;
    private List<String> serviceNamesInScenario;

    private Map<String, Element> diagramElements;
    private Map<Integer, Integer> yOffsets;

    private Set<String> servicesBeingProcessed;

    private final int MAX_DEPTH = 100;

    private String rightClickedServiceName;

    private Service selectedServiceDetails;
    private Map<String, Map<String, Service>> servicesByScenario = new HashMap<>();
    private List<String> availableServiceLines;
    private Map<String, Service> schemaExecutionServicesCache = new HashMap<>();

    private String selectedServiceLineName;
    private String formInputValue;
    private List<Item> contexteItemsForForm = new ArrayList<>();
    private Map<String, String> contexteItemValues = new HashMap<>();
    private Service selectedServiceLineDetails;


    @PostConstruct
    public void init() {
        model = new DefaultDiagramModel();
        model.setMaxConnections(-1);

        diagramElements = new HashMap<>();
        yOffsets = new HashMap<>();
        servicesBeingProcessed = new HashSet<>();

        loadScenarioNames();
        if (scenarioNames != null) {
            for (String scenarioName : scenarioNames) {
                // Charger TOUS les services pour chaque scénario au démarrage
                // Cela assure que servicesByScenario est peuplé et que la couleur est persistée
                loadAllServicesInScenario(scenarioName);
            }
        }

        // Cette méthode charge les services de schemaExecution et ne doit PAS les modifier.
        loadAndFormatServiceDefinitionsForDisplay();

        if (scenarioNames != null && !scenarioNames.isEmpty()) {
            selectedScenario = scenarioNames.get(0);
            loadServiceNamesForSelectedScenario();
            if (serviceNamesInScenario != null && !serviceNamesInScenario.isEmpty()) {
                selectedService = serviceNamesInScenario.get(0);
                loadDiagram();
            }
        }
    }
    
    // chargement du fichier dans le formulaire
public void handleFileUpload(FileUploadEvent event) {
    try {
        // Récupérer l'attribut passé depuis l'XHTML
        Item fileContextItem = (Item) event.getComponent().getAttributes().get("fileContextItem");
        
        if (fileContextItem != null) {
            // Récupérer le fichier téléchargé
            UploadedFile file = event.getFile();
            
            if (file != null && file.getFileName() != null && !file.getFileName().trim().isEmpty()) {
                
                // Vérification de la taille du fichier
                if (file.getSize() > 10000000) { // 10MB max
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, 
                            "Erreur", "Le fichier est trop volumineux (max 10MB)"));
                    return;
                }
                
                // Stocker le nom du fichier
                fileContextItem.setValue(file.getFileName());
                
                // Optionnel : Sauvegarder le fichier sur le serveur
                String uploadPath = "/path/to/upload/directory/"; // À adapter selon votre configuration
                String fileName = System.currentTimeMillis() + "_" + file.getFileName();
                
                try {
                    // Créer le répertoire s'il n'existe pas
                    File uploadDir = new File(uploadPath);
                    if (!uploadDir.exists()) {
                        uploadDir.mkdirs();
                    }
                    
                    // Sauvegarder le fichier
                    File savedFile = new File(uploadPath + fileName);
                    try (InputStream input = file.getInputStream();
                         OutputStream output = new FileOutputStream(savedFile)) {
                        
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = input.read(buffer)) > 0) {
                            output.write(buffer, 0, length);
                        }
                    }
                    
                    // Optionnel : stocker le chemin complet au lieu du nom
                    // fileContextItem.setValue(savedFile.getAbsolutePath());
                    
                    // Message de succès
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_INFO, 
                            "Succès", 
                            "Fichier '" + file.getFileName() + "' uploadé avec succès pour " + fileContextItem.getName()));
                            
                } catch (IOException e) {
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, 
                            "Erreur", 
                            "Erreur lors de la sauvegarde du fichier: " + e.getMessage()));
                    e.printStackTrace();
                }
                
            } else {
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_WARN, 
                        "Attention", "Aucun fichier sélectionné"));
            }
        } else {
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, 
                    "Erreur", "Impossible de récupérer le contexte du fichier"));
        }
        
    } catch (Exception e) {
        FacesContext.getCurrentInstance().addMessage(null, 
            new FacesMessage(FacesMessage.SEVERITY_ERROR, 
                "Erreur", "Erreur inattendue: " + e.getMessage()));
        e.printStackTrace();
    }
}
    private void validateAndPersistServiceColor(Service service, Path filePath) {
        if (service == null || filePath == null) {
            return;
        }

        boolean hasEmptyContexteItem = false;
        if (service.getContexte() != null && service.getContexte().getItems() != null) {
            for (Item item : service.getContexte().getItems()) {
                if (item == null || item.getValue() == null || item.getValue().trim().isEmpty()) {
                    hasEmptyContexteItem = true;
                    break;
                }
            }
        } else {
            hasEmptyContexteItem = true; // Si pas de contexte ou pas d'items, on marque comme "non vérifié"
        }

        boolean hasEmptyProvideItem = false;
        if (service.getProvide() != null && service.getProvide().getItems() != null) {
            for (Item item : service.getProvide().getItems()) {
                if (item == null || item.getValue() == null || item.getValue().trim().isEmpty()) {
                    hasEmptyProvideItem = true;
                    break;
                }
            }
        } else {
            hasEmptyProvideItem = true; // Même logique que pour le contexte
        }

        String currentColor = service.getColor();
        String desiredColor = null;

        if (hasEmptyContexteItem || hasEmptyProvideItem) {
            desiredColor = "red";
        }

        // Vérifier si une modification est nécessaire pour éviter des écritures inutiles
        // La comparaison doit être robuste, y compris si l'un est null et l'autre "null" (string)
        if (!Objects.equals(currentColor, desiredColor) &&
            !(currentColor == null && "null".equals(desiredColor))) { // Éviter l'écriture si null et "null" string
            
            service.setColor(desiredColor); // Mettre à jour l'objet en mémoire

            try {
                JAXBContext jaxbContext = JAXBContext.newInstance(Service.class);
                Marshaller jaxbMarshaller = jaxbContext.createMarshaller();
                jaxbMarshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
                jaxbMarshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");

                try (FileWriter writer = new FileWriter(filePath.toFile())) {
                    jaxbMarshaller.marshal(service, writer);
                    System.out.println("Fichier XML mis à jour pour le service '" + service.getName() + "' avec couleur '" + (desiredColor != null ? desiredColor : "null") + "' à " + filePath);
                }
            } catch (JAXBException | IOException e) {
                System.err.println("Erreur lors de l'écriture du fichier XML pour le service '" + service.getName() + "' à " + filePath + ": " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            // System.out.println("Service '" + service.getName() + "' : Pas de changement de couleur nécessaire dans le fichier à " + filePath + ".");
        }
    }


    // Cette méthode ne doit charger que les services de schemaExecution et ne PAS les modifier.
    private void loadAndFormatServiceDefinitionsForDisplay() {
        availableServiceLines = new ArrayList<>();
        FacesContext context = FacesContext.getCurrentInstance();
        String basePath = context.getExternalContext().getRealPath("/WEB-INF/data/schemaExecution");

        File directory = new File(basePath);
        if (!directory.exists() || !directory.isDirectory()) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur", "Dossier 'schemaExecution' introuvable: " + basePath));
            System.err.println("Dossier 'schemaExecution' introuvable: " + basePath);
            return;
        }

        try (Stream<Path> paths = Files.walk(Paths.get(basePath))) {
            List<File> xmlFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".xml"))
                    .map(Path::toFile)
                    .sorted(Comparator.comparing(File::getName))
                    .collect(Collectors.toList());

            JAXBContext jaxbContext = JAXBContext.newInstance(Service.class);
            Unmarshaller jaxbUnmarshaller = jaxbContext.createUnmarshaller();

            int serviceCounter = 1;
            for (File xmlFile : xmlFiles) {
                try (InputStream is = new java.io.FileInputStream(xmlFile)) {
                    Service service = (Service) jaxbUnmarshaller.unmarshal(is);
                    String serviceName = xmlFile.getName().substring(0, xmlFile.getName().length() - 4);
                    service.setName(serviceName);

                    // AUCUN APPEL À validateAndPersistServiceColor() OU validateServiceInMemory() ICI.
                    // Le service sera chargé tel quel, sans modification de sa couleur par cette méthode.

                    schemaExecutionServicesCache.put(serviceName, service);
                    String formattedServiceLine = formatServiceForDisplay(service, serviceCounter);
                    availableServiceLines.add(formattedServiceLine);
                    serviceCounter++;
                } catch (JAXBException e) {
                    context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur JAXB", "Impossible de désérialiser le fichier XML " + xmlFile.getName() + ": " + e.getMessage()));
                    System.err.println("Erreur JAXB lors de la lecture de " + xmlFile.getName() + ": " + e.getMessage());
                    availableServiceLines.add("S_" + serviceCounter + ": ERREUR_LECTURE_XML - " + xmlFile.getName());
                    serviceCounter++;
                } catch (IOException e) {
                    context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur Lecture Fichier", "Impossible de lire le fichier " + xmlFile.getName() + ": " + e.getMessage()));
                    System.err.println("Erreur lors de la lecture du fichier " + xmlFile.getName() + ": " + e.getMessage());
                    availableServiceLines.add("S_" + serviceCounter + ": ERREUR_LECTURE_FICHIER - " + xmlFile.getName());
                    serviceCounter++;
                }
            }
        } catch (Exception e) {
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur Scan Dossier", "Impossible de lister les fichiers dans 'schemaExecution': " + e.getMessage()));
            System.err.println("Erreur lors de la lecture des fichiers dans 'schemaExecution': " + e.getMessage());
        }
    }

    private String formatServiceForDisplay(Service service, int counter) {
        StringBuilder sb = new StringBuilder();
        sb.append("S").append(counter).append(": ");
        sb.append(service.getName());

        // Contexte
        if (service.getContexte() != null && service.getContexte().getItems() != null && !service.getContexte().getItems().isEmpty()) {
            Item lastContexteItem = service.getContexte().getItems().get(service.getContexte().getItems().size() - 1);
            sb.append("(").append(lastContexteItem.getName()).append(")");
        } else {
            sb.append("(N/A Contexte)");
        }

        // Provide
        if (service.getProvide() != null && service.getProvide().getItems() != null && !service.getProvide().getItems().isEmpty()) {
            Item lastProvideItem = service.getProvide().getItems().get(service.getProvide().getItems().size() - 1);
            sb.append("<").append(lastProvideItem.getName()).append(">");
        } else {
            sb.append("<N/A Provide>");
        }

        // Uses (dépendances)
        if (service.getUses() != null && !service.getUses().isEmpty()) {

            // Nouvelle logique pour la gestion des dépendances
            for (int i = 0; i < service.getUses().size(); i++) {
                Use use = service.getUses().get(i);

                // Règle 2 : Supprimer la dépendance si elle est vers soi-même
                if (service.getName().equals(use.getServiceName())) {
                    // On passe à l'itération suivante sans rien ajouter à la chaîne
                    continue; 
                }

                // Règle 1 : Gérer les séparateurs de dépendances
                if (i == 0) {
                    // Pour la première dépendance (après les filtres), on ajoute la flèche
                    sb.append(" →  ");
                } else {
                    // Pour les dépendances suivantes, on ajoute un espace
                    sb.append(" ");
                }

                sb.append(use.getServiceName());

                // InputParameter
                if (use.getInputParameter() != null && !use.getInputParameter().getItems().isEmpty()) {
                    Item lastInputItem = use.getInputParameter().getItems().get(use.getInputParameter().getItems().size() - 1);
                    sb.append("(").append(lastInputItem.getName()).append(")");
                } else {
                    sb.append("(N/A Input)");
                }

                // OutputParameter
                if (use.getOutputParameter() != null && !use.getOutputParameter().getItems().isEmpty()) {
                    Item lastOutputItem = use.getOutputParameter().getItems().get(use.getOutputParameter().getItems().size() - 1);
                    sb.append("<").append(lastOutputItem.getName()).append(">");
                } else {
                    sb.append("<N/A Output>");
                }
            }
        }
        return sb.toString();
    }
    
    private void loadAllServicesInScenario(String scenarioName) {
        System.out.println("Chargement des services pour le scénario: " + scenarioName);

        servicesByScenario.putIfAbsent(scenarioName, new HashMap<>());
        Map<String, Service> servicesInScenario = servicesByScenario.get(scenarioName);

        ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
        String scenarioDirPath = externalContext.getRealPath("/WEB-INF/data/instance/" + scenarioName);
        File scenarioDir = new File(scenarioDirPath);

        if (scenarioDir.exists() && scenarioDir.isDirectory()) {
            File[] xmlFiles = scenarioDir.listFiles(new FileFilter() {
                @Override
                public boolean accept(File file) {
                    return file.isFile() && file.getName().endsWith(".xml") && !file.getName().equals("Artefact.xml");
                }
            });

            if (xmlFiles != null) {
                for (File file : xmlFiles) {
                    String serviceName = file.getName().replace(".xml", "");
                    Path serviceFilePath = file.toPath(); // Obtenir le chemin du fichier complet

                    try (InputStream xmlStream = new java.io.FileInputStream(file)) {
                        if (xmlStream != null) {
                            JAXBContext jaxbContext = JAXBContext.newInstance(Service.class);
                            Unmarshaller jaxbUnmarshaller = jaxbContext.createUnmarshaller();

                            Service service = (Service) jaxbUnmarshaller.unmarshal(xmlStream);
                            service.setName(serviceName);

                            // --- APPEL DE LA MÉTHODE DE VALIDATION ET PERSISTANCE ---
                            validateAndPersistServiceColor(service, serviceFilePath);
                            // --- FIN APPEL ---

                            servicesInScenario.put(serviceName, service);
                            System.out.println("Service chargé: " + serviceName + (service.getColor() != null ? " (marqué en rouge)" : "") + " pour le scénario: " + scenarioName);
                        } else {
                            System.err.println("Le flux XML est null pour : " + file.getName() + " dans le scénario : " + scenarioName);
                            // Créer un service d'erreur si le flux est null
                            Service errorService = new Service();
                            errorService.setName(serviceName + " (Erreur Lecture Stream)");
                            errorService.setColor("red");
                            servicesInScenario.put(serviceName, errorService);
                        }
                    } catch (JAXBException | IOException e) {
                        System.err.println("Erreur lors du chargement du XML de service : " + file.getName() + " - " + e.getMessage());
                        e.printStackTrace();
                        Service errorService = new Service();
                        errorService.setName(serviceName + " (Erreur Lecture)");
                        errorService.setColor("red");
                        servicesInScenario.put(serviceName, errorService);
                    }
                }
            }
        } else {
            System.err.println("Répertoire du scénario introuvable ou n'est pas un répertoire : " + scenarioDirPath);
        }
    }

    public void loadScenarioNames() {
        scenarioNames = new ArrayList<>();
        ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
        String realPath = externalContext.getRealPath("/WEB-INF/data/instance");
        File instanceDir = new File(realPath);

        if (instanceDir.exists() && instanceDir.isDirectory()) {
            File[] scenarioDirs = instanceDir.listFiles(new FileFilter() {
                @Override
                public boolean accept(File pathname) {
                    return pathname.isDirectory();
                }
            });
            if (scenarioDirs != null) {
                Set<String> sortedNames = new TreeSet<>();
                for (File dir : scenarioDirs) {
                    sortedNames.add(dir.getName());
                }
                scenarioNames.addAll(sortedNames);
            }
        } else {
            System.err.println("Répertoire de l'instance introuvable ou n'est pas un répertoire : " + realPath);
        }
    }

    public void loadServiceNamesForSelectedScenario() {
        serviceNamesInScenario = new ArrayList<>();
        if (selectedScenario == null || selectedScenario.isEmpty()) {
            return;
        }

        Map<String, Service> servicesInScenario = servicesByScenario.get(selectedScenario);
        if (servicesInScenario != null && !servicesInScenario.isEmpty()) {
            Set<String> sortedNames = new TreeSet<>(servicesInScenario.keySet());
            serviceNamesInScenario.addAll(sortedNames);
        } else {
            System.err.println("Aucun service trouvé dans le cache pour le scénario : " + selectedScenario);
        }
    }

    public void onScenarioChange() {
        loadServiceNamesForSelectedScenario();
        if (serviceNamesInScenario != null && !serviceNamesInScenario.isEmpty()) {
            selectedService = serviceNamesInScenario.get(0);
            loadDiagram();
        } else {
            model = new DefaultDiagramModel();
            selectedService = null;
        }
    }

    public void loadDiagram() {
        model = new DefaultDiagramModel();
        model.setMaxConnections(-1);

        diagramElements = new HashMap<>();
        yOffsets = new HashMap<>();
        servicesBeingProcessed = new HashSet<>();

        if (selectedScenario == null || selectedService == null || selectedScenario.isEmpty() || selectedService.isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "Attention", "Veuillez sélectionner un scénario et un service."));
            return;
        }

        try {
            Service rootService = getServiceDefinition(selectedService, selectedScenario);

            if (rootService == null) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur de chargement", "Le service '" + selectedService + "' n'a pas pu être trouvé dans le scénario '" + selectedScenario + "'."));
                return;
            }
            if (rootService.getName() == null || rootService.getName().contains("(Non Trouvé)") || rootService.getName().contains("(Erreur Lecture Stream)") || rootService.getName().contains("(Erreur XML)")) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur de chargement", "Le service '" + selectedService + "' n'a pas pu être chargé correctement : " + rootService.getName()));
                return;
            }

            int initialX = 50;
            int initialY = 50;

            buildDiagramFromService(rootService, null, initialX, initialY, 0);

        } catch (Exception e) {
            System.err.println("Erreur lors du chargement du diagramme : " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur", "Une erreur inattendue est survenue lors de la construction du diagramme."));
        }
    }

    public void handleServiceLineRightClick() {
        System.out.println("=== handleServiceLineRightClick appelé (P:DATALIST) ===");
        System.out.println("Ligne sélectionnée: " + selectedServiceLineName);

        if (selectedServiceLineName != null && !selectedServiceLineName.isEmpty()) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Service de liste sélectionné",
                            "Ligne: " + selectedServiceLineName));
        } else {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "Aucune ligne sélectionnée",
                            "Veuillez sélectionner une ligne de service."));
        }
        System.out.println("=== Fin handleServiceLineRightClick ===");
    }

    public void handleServiceRightClick() {
        System.out.println("=== handleServiceRightClick appelé (DIAGRAMME) ===");

        if (rightClickedServiceName != null && !rightClickedServiceName.isEmpty()) {
            String cleanedServiceName = cleanServiceName(rightClickedServiceName);

            System.out.println("Service du diagramme sélectionné: " + cleanedServiceName);
            System.out.println("Scénario actuel: " + selectedScenario);

            loadServiceDetailsForDiagram(cleanedServiceName);

        } else {
            System.out.println("ERREUR: rightClickedServiceName est null ou vide");
            selectedServiceDetails = null;

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur",
                            "Impossible de récupérer le nom du service sélectionné."));
        }
        System.out.println("=== Fin handleServiceRightClick ===");
    }

    private String cleanServiceName(String serviceName) {
        if (serviceName == null) return null;

        return serviceName
                .replace(" (Max Profondeur)", "")
                .replace(" (Cycle)", "")
                .replace(" (Non Trouvé)", "")
                .replace(" (Erreur Lecture Stream)", "")
                .replace(" (Erreur XML)", "")
                .replace(" (Erreur Lecture)", "") // Ajouté pour être complet
                .trim();
    }

    private void loadServiceDetailsForDiagram(String serviceName) {
        System.out.println("=== loadServiceDetailsForDiagram appelé ===");
        System.out.println("Service: " + serviceName);
        System.out.println("Scénario: " + selectedScenario);

        if (serviceName != null && !serviceName.isEmpty() &&
                selectedScenario != null && !selectedScenario.isEmpty()) {

            // getServiceDefinition va gérer le chargement depuis le cache ou le fichier
            // et appliquer la persistance de la couleur si c'est un service d'instance.
            Service service = getServiceDefinition(serviceName, selectedScenario);
            if (service != null) {
                selectedServiceDetails = service;
                System.out.println("Détails du service chargés avec succès: " + selectedServiceDetails.getName());
            } else {
                System.out.println("ERREUR: Service non trouvé ou en erreur: " + serviceName);
                selectedServiceDetails = null;
            }
        } else {
            System.out.println("ERREUR: serviceName ou selectedScenario est null/vide");
            selectedServiceDetails = null;
        }
        System.out.println("=== Fin loadServiceDetailsForDiagram ===");
    }

    public void showServiceDetails() {
        System.out.println("=== showServiceDetails appelé ===");

        if (selectedServiceDetails != null) {
            System.out.println("Affichage des détails pour: " + selectedServiceDetails.getName());
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Détails affichés",
                            "Service: " + selectedServiceDetails.getName()));
        } else {
            System.out.println("WARN: selectedServiceDetails est null");
            if (rightClickedServiceName != null && !rightClickedServiceName.isEmpty()) {
                loadServiceDetailsForDiagram(cleanServiceName(rightClickedServiceName));
            }

            if (selectedServiceDetails == null) {
                System.out.println("Affichage des détails pour: " + "null");
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur",
                                "Aucun détail de service disponible. Veuillez d'abord faire un clic droit sur un nœud du diagramme."));
            }
        }
        System.out.println("=== Fin showServiceDetails ===");
    }

    private void buildDiagramFromService(Service currentService, Element parentElement, int x, int y, int depth) {
        String serviceName = (currentService != null && currentService.getName() != null) ? currentService.getName() : "UnknownService";
        String serviceColor = (currentService != null) ? currentService.getColor() : null; // Récupérer la couleur

        if (currentService == null || currentService.getName() == null || currentService.getName().isEmpty() ||
                currentService.getName().contains("(Non Trouvé)") ||
                currentService.getName().contains("(Erreur Lecture Stream)") ||
                currentService.getName().contains("(Erreur XML)") ||
                currentService.getName().contains("(Erreur Lecture)")) {

            if (parentElement != null) {
                Element phantomElement = diagramElements.get(cleanServiceName(serviceName));
                if (phantomElement == null) {
                    int currentYOffset = yOffsets.getOrDefault(depth, 0);
                    yOffsets.put(depth, currentYOffset + 80);
                    phantomElement = createElement(serviceName, x + "px", (y + currentYOffset) + "px", "red");
                    model.addElement(phantomElement);
                    diagramElements.put(cleanServiceName(serviceName), phantomElement);
                }
                if (!parentElement.equals(phantomElement) && !connectionExists(parentElement, phantomElement)) {
                    model.connect(createConnection(parentElement, phantomElement));
                }
            }
            return;
        }

        if (depth > MAX_DEPTH) {
            if (parentElement != null) {
                Element elementAtMaxDepth = diagramElements.get(cleanServiceName(serviceName));
                if (elementAtMaxDepth == null) {
                    int currentYOffset = yOffsets.getOrDefault(depth, 0);
                    yOffsets.put(depth, currentYOffset + 80);
                    elementAtMaxDepth = createElement(serviceName + " (Max Profondeur)", x + "px", (y + currentYOffset) + "px", serviceColor);
                    model.addElement(elementAtMaxDepth);
                    diagramElements.put(cleanServiceName(serviceName), elementAtMaxDepth);
                }
                if (!parentElement.equals(elementAtMaxDepth) && !connectionExists(parentElement, elementAtMaxDepth)) {
                    model.connect(createConnection(parentElement, elementAtMaxDepth));
                }
            }
            return;
        }

        if (servicesBeingProcessed.contains(serviceName)) {
            Element cyclicElement = diagramElements.get(cleanServiceName(serviceName));
            if (cyclicElement == null) {
                int currentYOffset = yOffsets.getOrDefault(depth, 0);
                yOffsets.put(depth, currentYOffset + 80);
                cyclicElement = createElement(serviceName + " (Cycle)", x + "px", (y + currentYOffset) + "px", serviceColor);
                model.addElement(cyclicElement);
                diagramElements.put(cleanServiceName(serviceName), cyclicElement);
            }
            if (parentElement != null && !parentElement.equals(cyclicElement) && !connectionExists(parentElement, cyclicElement)) {
                model.connect(createConnection(parentElement, cyclicElement));
            }
            return;
        }

        servicesBeingProcessed.add(serviceName);

        Element currentElement = diagramElements.get(cleanServiceName(serviceName));
        if (currentElement == null) {
            int currentYOffset = yOffsets.getOrDefault(depth, 0);
            yOffsets.put(depth, currentYOffset + 100);

            currentElement = createElement(serviceName, x + "px", (y + currentYOffset) + "px", serviceColor);
            model.addElement(currentElement);
            diagramElements.put(cleanServiceName(serviceName), currentElement);
        }

        if (parentElement != null) {
            if (!parentElement.equals(currentElement) && !connectionExists(parentElement, currentElement)) {
                model.connect(createConnection(parentElement, currentElement));
            }
        }

        if (currentService.getUses() != null) {
            int childYOffset = 0;
            for (Use use : currentService.getUses()) {
                String usedServiceName = use.getServiceName();
                if (usedServiceName != null && !usedServiceName.isEmpty()) {
                    Service usedServiceDefinition = getServiceDefinition(usedServiceName, selectedScenario);

                    int nextX = x + 200;
                    int nextY = y + childYOffset + yOffsets.getOrDefault(depth + 1, 0);

                    buildDiagramFromService(usedServiceDefinition, currentElement, nextX, nextY, depth + 1);

                    childYOffset += 80;

                    Element targetElement = diagramElements.get(cleanServiceName(usedServiceName));
                    if (targetElement != null) {
                        if (!currentElement.equals(targetElement) && !connectionExists(currentElement, targetElement)) {
                            model.connect(createConnection(currentElement, targetElement));
                        }
                    } else {
                        System.err.println("ERREUR: L'élément cible pour " + usedServiceName + " n'a pas été trouvé après buildDiagramFromService.");
                    }
                }
            }
        }

        servicesBeingProcessed.remove(serviceName);
    }

    private Element createElement(String label, String x, String y, String color) {
        Element element = new Element(label);
        element.setX(x);
        element.setY(y);
        if ("red".equals(color)) {
            element.setStyleClass("ui-diagram-element service-red");
        } else {
            element.setStyleClass("ui-diagram-element");
        }
        return element;
    }

    private Connection createConnection(Element source, Element target) {
        if (source != null && target != null && source.equals(target)) {
            return null;
        }

        EndPoint sourceEndPoint = findOrCreateEndPoint(source, EndPointAnchor.RIGHT);
        EndPoint targetEndPoint = findOrCreateEndPoint(target, EndPointAnchor.LEFT);

        Connection conn = new Connection(sourceEndPoint, targetEndPoint);
        conn.getOverlays().add(new ArrowOverlay(20, 20, 1, 1));
        conn.setConnector(new FlowChartConnector());
        return conn;
    }

    private EndPoint findOrCreateEndPoint(Element element, EndPointAnchor anchor) {
        for (EndPoint ep : element.getEndPoints()) {
            if (ep.getAnchor() == anchor) {
                return ep;
            }
        }
        DotEndPoint newEndPoint = new DotEndPoint(anchor);
        newEndPoint.setRadius(5);
        element.addEndPoint(newEndPoint);
        return newEndPoint;
    }

    private boolean connectionExists(Element source, Element target) {
        if (source.equals(target)) {
            return false;
        }

        for (Connection existingConn : model.getConnections()) {
            EndPoint existingSourceEp = existingConn.getSource();
            EndPoint existingTargetEp = existingConn.getTarget();

            boolean sourceMatches = source.getEndPoints().contains(existingSourceEp);
            boolean targetMatches = target.getEndPoints().contains(existingTargetEp);

            if (sourceMatches && targetMatches) {
                return true;
            }
        }
        return false;
    }

    /**
     * Méthode corrigée pour récupérer un service d'un scénario spécifique.
     * Elle vérifie le cache, charge depuis le fichier si nécessaire, et applique
     * la logique de validation et persistance de la couleur si le service est chargé d'un fichier.
     */
    private Service getServiceDefinition(String serviceName, String scenario) {
        System.out.println("Recherche du service: " + serviceName + " dans le scénario: " + scenario);

        // 1. Vérifier le cache du scénario
        if (servicesByScenario.containsKey(scenario)) {
            Map<String, Service> servicesInScenario = servicesByScenario.get(scenario);
            if (servicesInScenario.containsKey(serviceName)) {
                Service cachedService = servicesInScenario.get(serviceName);
                System.out.println("Service trouvé dans le cache du scénario: " + serviceName + (cachedService.getColor() != null ? " (marqué en rouge)" : ""));
                return cachedService;
            }
        }

        System.err.println("Service '" + serviceName + "' non trouvé dans le cache pour le scénario '" + scenario + "'. Tentative de chargement direct depuis le fichier.");

        ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
        String resourcePath = "/WEB-INF/data/instance/" + scenario + "/" + serviceName + ".xml";
        String realPath = externalContext.getRealPath(resourcePath); // Nécessaire pour obtenir le Path pour la persistance

        if (realPath == null) {
            System.err.println("Chemin réel du fichier non trouvé pour: " + resourcePath);
            Service errorService = new Service();
            errorService.setName(serviceName + " (Non Trouvé)");
            errorService.setColor("red"); // Les services non trouvés sont toujours rouges
            // Ajouter ce service d'erreur au cache pour éviter de le rechercher à nouveau
            servicesByScenario.putIfAbsent(scenario, new HashMap<>());
            servicesByScenario.get(scenario).put(serviceName, errorService);
            return errorService;
        }

        Path filePath = Paths.get(realPath); // Le Path complet pour l'écriture

        try (InputStream xmlStream = externalContext.getResourceAsStream(resourcePath)) {
            if (xmlStream != null) {
                JAXBContext jaxbContext = JAXBContext.newInstance(Service.class);
                Unmarshaller jaxbUnmarshaller = jaxbContext.createUnmarshaller();

                Service loadedService = (Service) jaxbUnmarshaller.unmarshal(xmlStream);
                loadedService.setName(serviceName); // Assurez-vous que le nom est défini

                // --- APPEL DE LA MÉTHODE DE VALIDATION ET PERSISTANCE APRÈS CHARGEMENT DU FICHIER ---
                validateAndPersistServiceColor(loadedService, filePath);
                // --- FIN APPEL ---

                // Ajouter au cache du scénario après validation/persistance
                servicesByScenario.putIfAbsent(scenario, new HashMap<>());
                servicesByScenario.get(scenario).put(serviceName, loadedService);

                System.out.println("Service chargé à la volée, validé/persisté et mis en cache: " + serviceName + (loadedService.getColor() != null ? " (marqué en rouge)" : "") + " pour le scénario: " + scenario);
                return loadedService;
            } else {
                System.err.println("Impossible de lire le flux XML pour: " + resourcePath + ". Le fichier n'existe peut-être pas ou est inaccessible.");
                Service errorService = new Service();
                errorService.setName(serviceName + " (Non Trouvé)"); // Si le flux est null, c'est comme non trouvé
                errorService.setColor("red");
                servicesByScenario.putIfAbsent(scenario, new HashMap<>());
                servicesByScenario.get(scenario).put(serviceName, errorService);
                return errorService;
            }
        } catch (JAXBException e) {
            System.err.println("Erreur JAXB lors du désérialisation du XML de service pour " + serviceName + " dans " + scenario + " : " + e.getMessage());
            e.printStackTrace();
            Service errorService = new Service();
            errorService.setName(serviceName + " (Erreur XML)");
            errorService.setColor("red");
            servicesByScenario.putIfAbsent(scenario, new HashMap<>());
            servicesByScenario.get(scenario).put(serviceName, errorService);
            return errorService;
        } catch (IOException e) {
            System.err.println("Erreur IO lors de la lecture du flux XML pour " + serviceName + " dans " + scenario + " : " + e.getMessage());
            e.printStackTrace();
            Service errorService = new Service();
            errorService.setName(serviceName + " (Erreur Lecture Stream)");
            errorService.setColor("red");
            servicesByScenario.putIfAbsent(scenario, new HashMap<>());
            servicesByScenario.get(scenario).put(serviceName, errorService);
            return errorService;
        }
    }


    // --- Getters et Setters ---
    public String getRightClickedServiceName() {
        return rightClickedServiceName;
    }

    public void setRightClickedServiceName(String rightClickedServiceName) {
        this.rightClickedServiceName = rightClickedServiceName;
    }

    public Service getSelectedServiceDetails() {
        return selectedServiceDetails;
    }

    public void setSelectedServiceDetails(Service selectedServiceDetails) {
        this.selectedServiceDetails = selectedServiceDetails;
    }
    
// Nouvelle méthode pour charger le service à partir du répertoire "schemaExecution"
public String getFormattedServiceName(String serviceLine) {
    if (serviceLine == null || serviceLine.trim().isEmpty()) {
        return null;
    }

    // Le but est de trouver le premier mot avant la première parenthèse.
    // On peut utiliser une expression régulière plus simple pour cela.
    Pattern regex = Pattern.compile("([a-zA-Z0-9_]+)\\s*\\(");
    Matcher matcher = regex.matcher(serviceLine);
    
    if (matcher.find()) {
        return matcher.group(1).trim();
    }
    
    // Si l'expression régulière échoue, on tente une méthode plus simple.
    // On cherche le nom du service après 'S_n:' et avant le premier '(' ou '<'
    int colonIndex = serviceLine.indexOf(':');
    String servicePart = (colonIndex != -1) ? serviceLine.substring(colonIndex + 1) : serviceLine;

    int parenIndex = servicePart.indexOf('(');
    int arrowIndex = servicePart.indexOf('<');
    
    int endIndex = -1;
    if (parenIndex != -1 && arrowIndex != -1) {
        endIndex = Math.min(parenIndex, arrowIndex);
    } else if (parenIndex != -1) {
        endIndex = parenIndex;
    } else if (arrowIndex != -1) {
        endIndex = arrowIndex;
    }

    if (endIndex != -1) {
        return servicePart.substring(0, endIndex).trim();
    }
    
    return servicePart.trim();
}
    
    private Service getServiceSchemaDefinition(String serviceName) {
    System.out.println("Tentative de chargement du schéma de service: " + serviceName + " depuis le répertoire 'schemaExecution'");

    ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
    String resourcePath = "/WEB-INF/data/schemaExecution/" + serviceName + ".xml";

    System.out.println("Chemin de ressource : " + resourcePath);

    try (InputStream xmlStream = externalContext.getResourceAsStream(resourcePath)) {
        if (xmlStream != null) {
            System.out.println("Fichier XML trouvé. Début de l'unmarshalling.");
            JAXBContext jaxbContext = JAXBContext.newInstance(Service.class);
            Unmarshaller jaxbUnmarshaller = jaxbContext.createUnmarshaller();

            Service loadedService = (Service) jaxbUnmarshaller.unmarshal(xmlStream);
            loadedService.setName(serviceName);
            System.out.println("Schéma de service chargé avec succès pour: " + serviceName);
            return loadedService;
        } else {
            System.err.println("ERREUR: Impossible de trouver le fichier XML pour: " + resourcePath);
            return null; // Retourner null en cas d'échec
        }
    } catch (JAXBException | IOException e) {
        System.err.println("ERREUR: Erreur JAXB ou IO lors du chargement du schéma de service pour " + serviceName + " : " + e.getMessage());
        e.printStackTrace();
        return null; // Retourner null en cas d'exception
    }
}


// Méthode modifiée pour préparer le formulaire
public void prepareFormForServiceLine() {
    String serviceLineNameParam = FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap().get("serviceLineName");
   
    if (serviceLineNameParam != null) {
        this.selectedServiceLineName = serviceLineNameParam;
    }
    
    this.selectedServiceLineDetails = null;

    System.out.println("=== DEBUG prepareFormForServiceLine ===");
    System.out.println("selectedServiceLineName: " + selectedServiceLineName);
    
    String serviceName = getFormattedServiceName(selectedServiceLineName);
    System.out.println("Service name extrait: " + serviceName);

    if (serviceName != null && !serviceName.isEmpty()) {
        Service loadedService = getServiceSchemaDefinition(serviceName);
        
        if (loadedService != null) {
            System.out.println("Service chargé: " + loadedService.getName());
            System.out.println("Contexte: " + (loadedService.getContexte() != null ? "Présent" : "NULL"));
            if (loadedService.getContexte() != null) {
                System.out.println("Items contexte: " + (loadedService.getContexte().getItems() != null ? loadedService.getContexte().getItems().size() + " items" : "NULL"));
            }
            
            this.selectedServiceLineDetails = loadedService;
            if (this.selectedServiceLineDetails.getContexte() != null && this.selectedServiceLineDetails.getContexte().getItems() != null) {
                for (Item item : this.selectedServiceLineDetails.getContexte().getItems()) {
                    System.out.println("Item name: " + item.getName() + ", Item type: " + item.getType());
                }
            }
            System.out.println("ICI:" + selectedServiceLineDetails);

        } else {
            System.err.println("ERREUR: Service non chargé");
            this.selectedServiceLineDetails = null;
        }
    }
    System.out.println("=== FIN DEBUG ===");
}


    public String getContexteName() {
        StringBuilder result = new StringBuilder();
        boolean foundAnyContexteItem = false;

        if (selectedServiceDetails != null &&
                selectedServiceDetails.getContexte() != null &&
                selectedServiceDetails.getContexte().getItems() != null &&
                !selectedServiceDetails.getContexte().getItems().isEmpty()) {

            for (Item contexteItem : selectedServiceDetails.getContexte().getItems()) {
                String name = contexteItem.getName();
                String value = contexteItem.getValue();

                if (result.length() > 0) {
                    result.append("\n");
                }
                result.append(name).append(": ").append(value);
                foundAnyContexteItem = true;
            }
        }

        if (foundAnyContexteItem) {
            return result.toString();
        } else {
            return "N/A (Contexte)";
        }
    }

    public String getProvideName() {
        StringBuilder result = new StringBuilder();
        boolean foundAnyProvideItem = false;

        if (selectedServiceDetails != null &&
                selectedServiceDetails.getProvide() != null &&
                selectedServiceDetails.getProvide().getItems() != null &&
                !selectedServiceDetails.getProvide().getItems().isEmpty()) {

            for (Item provideItem : selectedServiceDetails.getProvide().getItems()) {
                String name = provideItem.getName();
                String value = provideItem.getValue();

                if (result.length() > 0) {
                    result.append("\n");
                }
                result.append(name).append(": ").append(value);
                foundAnyProvideItem = true;
            }
        }

        if (foundAnyProvideItem) {
            return result.toString();
        } else {
            return "N/A (Provide)";
        }
    }

    public void reloadThisService() {
        if (rightClickedServiceName != null && !rightClickedServiceName.isEmpty() && selectedScenario != null && !selectedScenario.isEmpty()) {
            String serviceToReload = cleanServiceName(rightClickedServiceName);

            System.out.println("Demande de rechargement du service : " + serviceToReload + " pour le scénario : " + selectedScenario);

            if (servicesByScenario.containsKey(selectedScenario)) {
                servicesByScenario.get(selectedScenario).remove(serviceToReload);
                System.out.println("Service '" + serviceToReload + "' supprimé du cache du scénario '" + selectedScenario + "'.");
            }

            // getServiceDefinition va le recharger depuis le fichier et le remettre en cache,
            // appliquant la logique de validation et persistance.
            selectedServiceDetails = getServiceDefinition(serviceToReload, selectedScenario);

            if (selectedServiceDetails != null && selectedServiceDetails.getName() != null &&
                    !selectedServiceDetails.getName().contains("(Non Trouvé)") &&
                    !selectedServiceDetails.getName().contains("(Erreur Lecture Stream)") &&
                    !selectedServiceDetails.getName().contains("(Erreur XML)")) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Rechargé",
                                "Service '" + serviceToReload + "' du scénario '" + selectedScenario + "' rechargé avec succès."));
                loadDiagram();
            } else {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur de rechargement",
                                "Échec du rechargement du service '" + serviceToReload + "' du scénario '" + selectedScenario + "'."));
            }
        } else {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "Attention", "Aucun service ou scénario n'est sélectionné pour le rechargement."));
        }
    }
    
//
public void reloadAndShowDetails() {
    System.out.println("=== reloadAndShowDetails appelé ===");

    // Étape 1: Tenter de recharger le service du cache
    if (rightClickedServiceName != null && !rightClickedServiceName.isEmpty()) {
        String serviceToReload = cleanServiceName(rightClickedServiceName);

        System.out.println("Début du rechargement et de l'affichage pour le service : " + serviceToReload);

        // Si le service existe déjà en cache pour ce scénario, le supprimer
        if (servicesByScenario.containsKey(selectedScenario)) {
            servicesByScenario.get(selectedScenario).remove(serviceToReload);
            System.out.println("Service '" + serviceToReload + "' supprimé du cache.");
        }

        // Tenter de recharger le service à partir du fichier
        // Note: La méthode getServiceDefinition() est supposée recharger et mettre en cache le service.
        selectedServiceDetails = getServiceDefinition(serviceToReload, selectedScenario);

        if (selectedServiceDetails != null && selectedServiceDetails.getName() != null &&
                !selectedServiceDetails.getName().contains("(Non Trouvé)")) {

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Rechargé",
                            "Service '" + serviceToReload + "' du scénario '" + selectedScenario + "' rechargé avec succès."));
            
            // Recharger le diagramme pour refléter les éventuels changements
            loadDiagram();
        } else {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Erreur de rechargement",
                            "Échec du rechargement du service '" + serviceToReload + "'."));
            
            // Assurez-vous que selectedServiceDetails est bien mis à jour
            selectedServiceDetails = null;
        }

    } else {
        // Gérer le cas où le nom de service est manquant
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_WARN, "Attention",
                        "Aucun service sélectionné pour l'opération."));
    }
    
    System.out.println("=== Fin reloadAndShowDetails ===");
}

    public void analyzeDependencies() {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Analyse", "Analyse des dépendances lancée."));
    }

    public List<String> getFormattedServiceListAsString() {
        if (availableServiceLines == null || availableServiceLines.isEmpty()) {
            System.out.println("DEBUG: availableServiceLines is null or empty. No services to return.");
            return new ArrayList<>();
        }
        System.out.println("DEBUG: Returning " + availableServiceLines.size() + " formatted service lines.");
        return availableServiceLines;
    }

    public List<String> getAvailableServiceLines() {
        return availableServiceLines;
    }

    public DefaultDiagramModel getModel() {
        return model;
    }

    public void setModel(DefaultDiagramModel model) {
        this.model = model;
    }

    public String getSelectedScenario() {
        return selectedScenario;
    }

    public void setSelectedScenario(String selectedScenario) {
        this.selectedScenario = selectedScenario;
    }

    public List<String> getScenarioNames() {
        return scenarioNames;
    }

    public void setScenarioNames(List<String> scenarioNames) {
        this.scenarioNames = scenarioNames;
    }

    public String getSelectedService() {
        return selectedService;
    }

    public void setSelectedService(String selectedService) {
        this.selectedService = selectedService;
    }

    public List<String> getServiceNamesInScenario() {
        return serviceNamesInScenario;
    }

    public void setServiceNamesInScenario(List<String> serviceNamesInScenario) {
        this.serviceNamesInScenario = serviceNamesInScenario;
    }

    public String getSelectedServiceLineName() {
        return selectedServiceLineName;
    }

    public void setSelectedServiceLineName(String selectedServiceLineName) {
        this.selectedServiceLineName = selectedServiceLineName;
    }

    public String getFormInputValue() {
        return formInputValue;
    }

    public void setFormInputValue(String formInputValue) {
        this.formInputValue = formInputValue;
    }
    public Service getSelectedServiceLineDetails() {
        return selectedServiceLineDetails;
    }

    public void setSelectedServiceLineDetails(Service selectedServiceLineDetails) {
        this.selectedServiceLineDetails = selectedServiceLineDetails;
    }

    
}