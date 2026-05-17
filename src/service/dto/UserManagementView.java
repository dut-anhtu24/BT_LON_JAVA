package service.dto;

public record UserManagementView(
	Long id,
	Long userId,
	String Name,
	String NenTang,
	String Nick,
	boolean Status
) {} 

