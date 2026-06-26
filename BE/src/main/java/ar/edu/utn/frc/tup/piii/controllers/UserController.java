package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.auth.CurrentUserProvider;
import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
 import ar.edu.utn.frc.tup.piii.dtos.users.UpdatePasswordRequest;                                                                                                         
 import ar.edu.utn.frc.tup.piii.dtos.users.UpdateUsernameRequest;                                                                                                         
 import ar.edu.utn.frc.tup.piii.dtos.users.UserResponse;                                                                                                                  
 import ar.edu.utn.frc.tup.piii.services.UserService;                                                                                                                     
 import ar.edu.utn.frc.tup.piii.services.exceptions.InvalidCurrentPasswordException;                                                                                      
 import ar.edu.utn.frc.tup.piii.services.exceptions.UsernameAlreadyTakenException;                                                                                        
 import io.swagger.v3.oas.annotations.Operation;                                                                                                                          
 import io.swagger.v3.oas.annotations.media.Content;                                                                                                                      
 import io.swagger.v3.oas.annotations.media.Schema;                                                                                                                       
 import io.swagger.v3.oas.annotations.responses.ApiResponse;                                                                                                              
 import io.swagger.v3.oas.annotations.responses.ApiResponses;     
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Gestión del perfil del usuario autenticado")
public class UserController {

    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(                                                                                                                                                          
              operationId = "updateUsername",                                                                                                                              
              summary = "Cambiar el username del usuario autenticado"                                                                                                      
      )                                                                                                                                                                    
      @ApiResponses({                                                                                                                                                      
              @ApiResponse(responseCode = "200", description = "Username actualizado",                                                                                     
                      content = @Content(schema = @Schema(implementation = UserResponse.class))),                                                                          
              @ApiResponse(responseCode = "400", description = "Validación fallida",                                                                                       
                      content = @Content(schema = @Schema(implementation = ErrorApi.class))),                                                                              
              @ApiResponse(responseCode = "409", description = "Username ya en uso",                                                                                       
                      content = @Content(schema = @Schema(implementation = ErrorApi.class)))                                                                               
      })                                                                                                                                                                   
      @PatchMapping("/me")                                                                                                                                                 
      public ResponseEntity<UserResponse> updateUsername(@RequestBody @Valid UpdateUsernameRequest request) {                                                              
          UserResponse response = userService.updateUsername(                                                                                                              
                  currentUserProvider.currentUser(), request);                                                                                                             
          return ResponseEntity.ok(response);                                                                                                                              
      } 
  
      @ExceptionHandler(UsernameAlreadyTakenException.class)                                                                                                               
      public ResponseEntity<ErrorApi> handleUsernameTaken(UsernameAlreadyTakenException ex) {                                                                              
          return ResponseEntity.status(HttpStatus.CONFLICT).body(ErrorApi.builder()                                                                                        
                  .timestamp(Instant.now().toString())                                                                                                                     
                  .status(HttpStatus.CONFLICT.value())                                                                                                                     
                  .error(HttpStatus.CONFLICT.getReasonPhrase())                                                                                                            
                  .message(ex.getMessage())                                                                                                                                
                  .build());                                                                                                                                               
      }                                                                                                                                                                    
                                                                                                                                                                           
      @PatchMapping("/me/password")                                                                                                                                        
      public ResponseEntity<Void> updatePassword(@RequestBody @Valid UpdatePasswordRequest request) {                                                                      
          userService.updatePassword(currentUserProvider.currentUser(), request);                                                                                          
          return ResponseEntity.noContent().build();                                                                                                                       
      }
  
      @ExceptionHandler(InvalidCurrentPasswordException.class)                                                                                                             
      public ResponseEntity<ErrorApi> handleInvalidCurrentPassword(InvalidCurrentPasswordException ex) {                                                                   
          return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ErrorApi.builder()                                                                                     
                  .timestamp(Instant.now().toString())                                                                                                                     
                  .status(HttpStatus.BAD_REQUEST.value())                                                                                                                  
                  .error(HttpStatus.BAD_REQUEST.getReasonPhrase())                                                                                                         
                  .message(ex.getMessage())                                                                                                                                
                  .build());                                                                                                                                               
      }
                .message(ex.getMessage())
                .build());
    }
}
