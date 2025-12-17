package poo.services;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import poo.helpers.Utils;
import poo.listas.TipoCancha;
import poo.model.Alquiler;
import poo.model.CanchaTennis;
import poo.model.InstalacionDeportiva;
import poo.model.Piscina;
import poo.model.Socio;
public class AlquilerService implements Service<Alquiler> {
    //ctrl y para adelantar.

    private List<Alquiler> list;
    private final String fileName;
    private List<Socio> socios;
    private Service<Socio>socioService;

    private List<InstalacionDeportiva> instalaciones;

   public AlquilerService(Service<Socio> socios) throws Exception {
    this.socioService = socios;
    fileName = Utils.getConfig("archivos").getString("alquileres");

    if (Utils.fileExists(fileName)) {
        load();
    } else {
        list = new ArrayList<>();
    }
}

    

    /*public AlquilerService(
            Service<Socio> socioService,
            List<InstalacionDeportiva> instalaciones) throws Exception {
        this.instalaciones = instalaciones;
        this.socios = socioService.load();
        fileName = Utils.getConfig("archivos").getString("alquileres");

        if (Utils.fileExists(fileName)) {
            load();
        } else {
            list = new ArrayList<>();
        }
    }*/

    @Override
    public JSONObject add(String strJson) throws Exception {
        Alquiler a = dataToAddOk(strJson);
        if (list.add(a)) {
            Utils.writeJSON(list, fileName);
        }
        return new JSONObject()
                .put("message", "ok")
                .put("data", a.toJSONObject());
    }

    @Override
    public JSONObject get(int index) {
        return list.get(index).toJSONObject();
    }

    @Override
    public JSONObject get(String id) throws Exception {
        Alquiler a = getItem(id);
        if (a == null) {
            throw new NoSuchElementException("No existe un alquiler con ID " + id);
        }
        return a.toJSONObject();
    }

    @Override
    public Alquiler getItem(String id) {
        return list.stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @Override
    public JSONObject getAll() {
        try {
            JSONArray arr = new JSONArray(Utils.readText(fileName));
            return new JSONObject()
                    .put("message", "ok")
                    .put("data", arr)
                    .put("size", arr.length());
        } catch (IOException | JSONException e) {
            Utils.printStackTrace(e);
            return Utils.keyValueToJson(
                    "message", "error al leer alquileres",
                    "error", e.getMessage());
        }
    }

    @Override
    public List<Alquiler> load() throws Exception {
        list = new ArrayList<>();
        JSONArray arr = new JSONArray(Utils.readText(fileName));
        for (int i = 0; i < arr.length(); i++) {
            list.add(new Alquiler(arr.getJSONObject(i)));
        }
        return list;
    }

    private void verificarCruceHorarios(Alquiler nuevoAlquiler) throws Exception {
    // Primero validar horarios, fechas y duración del alquiler
    validarHorariosYFechas(nuevoAlquiler);
    
    // Obtener la instalación deportiva y las fechas del nuevo alquiler
    InstalacionDeportiva instalacion = nuevoAlquiler.getInstalacionDeportiva();
    LocalDateTime inicio = nuevoAlquiler.getFechaHoraInicio();
    LocalDateTime fin = nuevoAlquiler.getFechaHoraFin();
    String idNuevo = nuevoAlquiler.getId();
    
    // Validar que las fechas no sean anteriores al año 2015
    if (inicio.getYear() < 2015 || fin.getYear() < 2015) {
        throw new IllegalArgumentException(
            "Las fechas del alquiler no pueden ser anteriores al año 2015. " +
            "Fecha inicio: " + inicio + ", Fecha fin: " + fin);
    }
    
    // Verificar cada alquiler existente
    for (Alquiler alquilerExistente : list) {
        // Si es el mismo alquiler (para casos de actualización) o no es la misma
        // instalación, no hay problema
        if (alquilerExistente.getId().equals(idNuevo) ||
                !alquilerExistente.getInstalacionDeportiva().equals(instalacion)) {
            continue;
        }
        
        // Obtener fechas del alquiler existente
        LocalDateTime inicioExistente = alquilerExistente.getFechaHoraInicio();
        LocalDateTime finExistente = alquilerExistente.getFechaHoraFin();
        
        // Verificar si hay cruces:
        // 1. El inicio del nuevo está entre el inicio y fin del existente
        // 2. El fin del nuevo está entre el inicio y fin del existente
        // 3. El nuevo engloba completamente al existente
        if ((inicio.isEqual(inicioExistente) || inicio.isAfter(inicioExistente)) && inicio.isBefore(finExistente) ||
                (fin.isAfter(inicioExistente) && (fin.isBefore(finExistente) || fin.isEqual(finExistente))) ||
                (inicio.isBefore(inicioExistente) && fin.isAfter(finExistente))) {
            
            throw new IllegalArgumentException(
                    "La instalación " + instalacion.getId() +
                            " ya está alquilada entre " + inicioExistente +
                            " y " + finExistente);
        }
    }
}
private void validarHorariosYFechas(Alquiler alquiler) throws Exception {
    LocalDateTime inicio = alquiler.getFechaHoraInicio();
    LocalDateTime fin = alquiler.getFechaHoraFin();
    
    // Validar que ambas fechas sean del mismo día
    if (!inicio.toLocalDate().equals(fin.toLocalDate())) {
        throw new IllegalArgumentException(
            "Las fechas de inicio y finalización deben ser del mismo día. " +
            "Fecha inicio: " + inicio.toLocalDate() + ", Fecha fin: " + fin.toLocalDate());
    }
    
    // Validar horarios de funcionamiento para fecha de inicio (7 AM - 9 PM)
    int horaInicio = inicio.getHour();
    if (horaInicio < 7 || horaInicio > 21) {
        throw new IllegalArgumentException(
            "La hora de inicio debe estar entre las 7:00 AM y las 9:00 PM. " +
            "Hora ingresada: " + inicio.getHour() + ":" + 
            String.format("%02d", inicio.getMinute()));
    }
    
    // Validar horarios de funcionamiento para fecha de fin (8 AM - 10 PM)
    int horaFin = fin.getHour();
    if (horaFin < 8 || horaFin > 22) {
        throw new IllegalArgumentException(
            "La hora de finalización debe estar entre las 8:00 AM y las 10:00 PM. " +
            "Hora ingresada: " + fin.getHour() + ":" + 
            String.format("%02d", fin.getMinute()));
    }
    
    // Validar que la fecha de fin no sea igual o anterior a la fecha de inicio
    if (fin.isEqual(inicio)) {
        throw new IllegalArgumentException(
            "La fecha y hora de fin no puede ser igual a la fecha y hora de inicio. " +
            "El alquiler debe tener una duración mayor a 0 horas. " +
            "Fecha inicio: " + inicio + ", Fecha fin: " + fin);
    }
    
    if (fin.isBefore(inicio)) {
        throw new IllegalArgumentException(
            "La fecha y hora de fin no puede ser anterior a la fecha y hora de inicio. " +
            "Fecha inicio: " + inicio + ", Fecha fin: " + fin);
    }
}



    // Para aplicar los cambios en el método update
    @Override
    public JSONObject update(String id, String strJson) throws Exception {
        Alquiler old = getItem(id);
        if (old == null) {
            throw new NoSuchElementException("No existe un alquiler con ID " + id);
        }
        JSONObject patch = new JSONObject(strJson);
        Alquiler updated = getUpdated(patch, old);
        // La verificación ya se hizo en getUpdated, así que procedemos con la
        // actualización
        int idx = list.indexOf(old);
        list.set(idx, updated);
        Utils.writeJSON(list, fileName);
        return new JSONObject()
                .put("message", "ok")
                .put("data", updated.toJSONObject());
    }

    @Override
    public JSONObject remove(String id) throws Exception {
        Alquiler a = getItem(id);
        if (a == null) {
            throw new NoSuchElementException("No existe un alquiler con ID " + id);
        }
        list.remove(a);
        Utils.writeJSON(list, fileName);
        return new JSONObject()
                .put("message", "ok")
                .put("data", a.toJSONObject());
    }

    // Modificar el método dataToAddOk para incluir la verificación
    @Override
    public Alquiler dataToAddOk(String strJson) throws Exception {
        JSONObject json = new JSONObject(strJson);

        // Generar ID si no viene
        if (!json.has("id") || json.getString("id").isBlank()) {
            json.put("id", Utils.getRandomKey(5));
        }

        // Crear un nuevo JSON para el alquiler con todos los datos completos
        JSONObject alquilerCompleto = new JSONObject(json.toString());

        // Si socio es un string (ID), buscar el objeto socio completo
        if (json.has("socio") && json.get("socio") instanceof String) {
            Socio socio = getSocio(json);
            alquilerCompleto.put("socio", socio.toJSONObject());
        }

        // Si instalacionDeportiva es un string (ID), buscar el objeto instalación
        // completo
        if (json.has("instalacionDeportiva") && json.get("instalacionDeportiva") instanceof String) {
            InstalacionDeportiva instalacion = getInstalacion(json);
            alquilerCompleto.put("instalacionDeportiva", instalacion.toJSONObject());
        }

        // Construye el alquiler con el JSON completo (con objetos de socio e
        // instalación)
        Alquiler a = new Alquiler(alquilerCompleto);

        // Evita duplicados por ID
        if (list.contains(a)) {
            throw new ArrayStoreException("Ya existe un alquiler con ID " + a.getId());
        }

        // Verificar cruce de horarios
        verificarCruceHorarios(a);

        return a;
    }

    // Modificar también el método getUpdated para incluir la verificación en
    // actualizaciones
    @Override
    public Alquiler getUpdated(JSONObject patch, Alquiler current) {
        // Copia los valores actuales
        Alquiler a = new Alquiler(current);

        if (patch.has("fechaHoraInicio")) {
            LocalDateTime inicio = LocalDateTime.parse(patch.getString("fechaHoraInicio"));
            a.setFechaHoraInicio(inicio);
        }
        if (patch.has("fechaHoraFin")) {
            LocalDateTime fin = LocalDateTime.parse(patch.getString("fechaHoraFin"));
            a.setFechaHoraFin(fin);
        }

        // Manejo de socio, puede ser un objeto JSON o un ID (String)
        if (patch.has("socio")) {
            try {
                if (patch.get("socio") instanceof String) {
                    // Si es un ID, buscar el socio
                    JSONObject jsonConSocioId = new JSONObject().put("socio", patch.getString("socio"));
                    Socio s = getSocio(jsonConSocioId);
                    a.setSocio(s);
                } else {
                    // Si es un objeto JSON, crear el socio directamente
                    Socio s = new Socio(patch.getJSONObject("socio"));
                    a.setSocio(s);
                }
            } catch (Exception e) {
                throw new IllegalArgumentException("Error al actualizar el socio: " + e.getMessage());
            }
        }

        // Manejo de instalación, puede ser un objeto JSON o un ID (String)
        if (patch.has("instalacionDeportiva")) {
            try {
                if (patch.get("instalacionDeportiva") instanceof String) {
                    // Si es un ID, buscar la instalación
                    JSONObject jsonConInstalacionId = new JSONObject().put("instalacionDeportiva",
                            patch.getString("instalacionDeportiva"));
                    InstalacionDeportiva inst = getInstalacion(jsonConInstalacionId);
                    a.setInstalacionDeportiva(inst);
                } else {
                    // Si es un objeto JSON, crear la instalación directamente
                    JSONObject instJson = patch.getJSONObject("instalacionDeportiva");
                    InstalacionDeportiva inst = InstalacionDeportiva.getInstance(instJson);
                    a.setInstalacionDeportiva(inst);
                }
            } catch (Exception e) {
                throw new IllegalArgumentException("Error al actualizar la instalación deportiva: " + e.getMessage());
            }
        }

        try {
            // Verificar cruce de horarios (esta verificación se debe hacer antes de guardar
            // el alquiler)
            verificarCruceHorarios(a);
        } catch (Exception e) {
            throw new IllegalArgumentException(e.getMessage());
        }

        return a;
    }

    @Override
    public Class<Alquiler> getDataType() {
        return Alquiler.class;
    }

    @Override
    public JSONObject size() {
        return new JSONObject()
                .put("message", "ok")
                .put("size", list.size());
    }

    /**
     * Busca una instalación deportiva basada en su ID proporcionado en un JSON
     * Este método es necesario cuando se recibe un alquiler que solo contiene
     * los IDs del socio y de la instalación deportiva.
     * 
     * @param json JSONObject que contiene el ID de la instalación deportiva
     * @return La instancia de InstalacionDeportiva correspondiente al ID
     * @throws Exception Si no se encuentra la instalación o si hay problemas con el
     *                   JSON
     */
    public InstalacionDeportiva getInstalacion(JSONObject json) throws Exception {
        if (!json.has("instalacionDeportiva")) {
            throw new IllegalArgumentException("El JSON no contiene el ID de la instalación deportiva");
        }

        String instalacionId = json.getString("instalacionDeportiva");

        // Buscar la instalación en la lista por su ID
        for (InstalacionDeportiva instalacion : instalaciones) {
            if (instalacion.getId().equals(instalacionId)) {
                return instalacion;
            }
        }

        // Si no se encuentra la instalación, lanzar una excepción
        throw new NoSuchElementException("No existe una instalación deportiva con ID " + instalacionId);
    }

    /**
     * Busca un socio basado en su ID proporcionado en un JSON
     * Este método es necesario cuando se recibe un alquiler que solo contiene
     * los IDs del socio y de la instalación deportiva.
     * 
     * @param json JSONObject que contiene el ID del socio
     * @return La instancia de Socio correspondiente al ID
     * @throws Exception Si no se encuentra el socio o si hay problemas con el JSON
     */
    public Socio getSocio(JSONObject json) throws Exception {
        if (!json.has("socio")) {
            throw new IllegalArgumentException("El JSON no contiene el ID del socio");
        }

        String socioId = json.getString("socio");

        // Si estamos usando SocioService, podemos buscar directamente
        if (socios instanceof List) {
            // Buscar en la lista de socios
            for (Socio socio : socios) {
                if (socio.getId().equals(socioId)) {
                    return socio;
                }
            }
        } else {
            // Buscar usando el servicio de socios si está disponible
            SocioService socioService = (SocioService) socios;
            Socio socio = socioService.getItem(socioId);
            if (socio != null) {
                return socio;
            }
        }

        // Si no se encuentra el socio, lanzar una excepción
        throw new NoSuchElementException("No existe un socio con ID " + socioId);
    }

    public JSONObject getAlquileresPiscinasOlimpicas() {
        try {
            // Cargamos la lista de alquileres si no está cargada
            if (list == null) {
                load();
            }

            // Crear una lista para almacenar los alquileres de piscinas olímpicas
            List<Alquiler> alquileresOlimpicos = new ArrayList<>();

            // Filtrar los alquileres que corresponden a piscinas olímpicas
            for (Alquiler alquiler : list) {
                InstalacionDeportiva instalacion = alquiler.getInstalacionDeportiva();

                // Verificar si la instalación es una piscina y si es olímpica
                if (instalacion instanceof Piscina && ((Piscina) instalacion).getOlimpica()) {
                    alquileresOlimpicos.add(alquiler);
                }
            }

            // Crear el array JSON con los datos de los alquileres
            JSONArray data = new JSONArray();
            for (Alquiler alquiler : alquileresOlimpicos) {
                data.put(alquiler.toJSONObject());
            }

            // Devolver el objeto JSON con el formato especificado
            return new JSONObject()
                    .put("data", data)
                    .put("size", alquileresOlimpicos.size())
                    .put("message", "Alquileres de piscinas olímpicas obtenidos con éxito");

        } catch (Exception e) {
            Utils.printStackTrace(e);
            return Utils.keyValueToJson(
                    "message", "error al obtener alquires de piscinas olimpicas",
                    "error", e.getMessage());
        }
    }

    public JSONObject getAlquileresCanchaTennisLadrillo() {
    try {
        // Cargamos la lista de alquileres si no está cargada
        if (list == null || list.isEmpty()) {
            load();
        }
        
        // Crear un mapa para agrupar los alquileres por cancha
        Map<String, List<Alquiler>> alquileresPorCancha = new HashMap<>();
        Map<String, InstalacionDeportiva> canchaMap = new HashMap<>();
        
        // Filtrar los alquileres que corresponden a canchas de tenis de ladrillo
        for (Alquiler alquiler : list) {
            InstalacionDeportiva instalacion = alquiler.getInstalacionDeportiva();
            
            // Verificar si la instalación es una cancha de tenis de ladrillo
            if (instalacion instanceof CanchaTennis) {
                CanchaTennis cancha = (CanchaTennis) instalacion;
                if (cancha.getTipoCancha() == TipoCancha.LADRILLO) {
                    String canchaId = cancha.getId();
                    
                    // Añadir la cancha al mapa si no existe
                    if (!alquileresPorCancha.containsKey(canchaId)) {
                        alquileresPorCancha.put(canchaId, new ArrayList<>());
                        canchaMap.put(canchaId, cancha);
                    }
                    
                    // Añadir el alquiler a la lista de la cancha correspondiente
                    alquileresPorCancha.get(canchaId).add(alquiler);
                }
            }
        }
        
        // Crear el array JSON con los datos agrupados
        JSONArray data = new JSONArray();
        for (Map.Entry<String, List<Alquiler>> entry : alquileresPorCancha.entrySet()) {
            String canchaId = entry.getKey();
            List<Alquiler> alquileres = entry.getValue();
            
            // Obtener la información de la cancha
            InstalacionDeportiva cancha = canchaMap.get(canchaId);
            JSONObject canchaJSON = cancha.toJSONObject();
            
            // Crear JSONArray con los alquileres de esta cancha
            JSONArray alquileresJSON = new JSONArray();
            for (Alquiler alquiler : alquileres) {
                alquileresJSON.put(alquiler.toJSONObject());
            }
            
            // Crear objeto JSON para esta cancha y sus alquileres
            JSONObject canchaConAlquileres = new JSONObject()
                .put("cancha", canchaJSON)
                .put("alquileres", alquileresJSON);
            
            data.put(canchaConAlquileres);
        }
        
        // Contar el número total de canchas con alquileres
        int totalCanchas = alquileresPorCancha.size();
        
        // Crear el objeto JSON final con el formato especificado
        JSONObject resultJSON = new JSONObject()
                .put("data", data)
                .put("size", totalCanchas)
                .put("message", "Alquileres de canchas Tennis de Ladrillo obtenidos con éxito");
        
        // Exportar el resultado a un archivo JSON
        try {
            // Asegurarse de que la carpeta 'data' exista
            Utils.createFolderIfNotExist(Utils.PATH);
            
            // Crear un archivo para los resultados
            String fileName = Utils.PATH + "alquileres_canchas_tennis_ladrillo.json";
            
            // Usar el método writeText de Utils para escribir el JSON en el archivo
            Utils.writeText(resultJSON.toString(4), fileName);
            
            // Añadir información sobre el archivo exportado al mensaje
            resultJSON.put("file_path", fileName);
        } catch (Exception e) {
            // Si hay un error al escribir el archivo, agregarlo al JSON de respuesta
            resultJSON.put("file_error", "Error al escribir el archivo JSON: " + e.getMessage());
        }
        
        return resultJSON;
                
    } catch (Exception e) {
        Utils.printStackTrace(e);
        return Utils.keyValueToJson(
                "message", "Error al obtener alquileres de canchas de tenis de ladrillo",
                "error", e.getMessage());
    }
}

    /*public JSONObject crearArchivo() {
        JSONObject insanity = getAlquileresCanchaTennisLadrillo();
        try {
            // Asegurarse de que la carpeta 'data' exista
            Utils.createFolderIfNotExist(Utils.PATH);

            // Crear un archivo para los resultados
            String fileName = Utils.PATH + "alquileresct-ladrillo.json";

            // Usar el método writeText de Utils para escribir el JSON en el archivo
            Utils.writeText(insanity.toString(4), fileName);

            // Añadir información sobre el archivo exportado al mensaje
            insanity.put("file_path", fileName);
        } catch (Exception e) {
            // Si hay un error al escribir el archivo, agregarlo al JSON de respuesta
            insanity.put("file_error", "Error al escribir el archivo JSON: " + e.getMessage());
        }

        return insanity;

    }*/
}
